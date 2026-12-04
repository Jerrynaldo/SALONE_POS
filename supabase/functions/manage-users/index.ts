import { createClient, type SupabaseClient } from "npm:@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, apikey, content-type, x-client-info",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

const allowedRoles = new Set(["ADMIN", "MANAGER", "CASHIER"]);

function json(data: unknown, status = 200): Response {
  return new Response(JSON.stringify(data), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

function cleanText(value: unknown, max: number): string {
  return typeof value === "string" ? value.trim().slice(0, max) : "";
}

function getSecretKey(): string {
  const legacy = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
  if (legacy) return legacy;
  try {
    const secretKeys = JSON.parse(Deno.env.get("SUPABASE_SECRET_KEYS") ?? "{}") as Record<string, string>;
    return secretKeys.default ?? "";
  } catch (_error) {
    return "";
  }
}

async function writeAudit(admin: SupabaseClient, actorId: string, action: string, entityId: string, details: Record<string, unknown>) {
  try {
    const { error } = await admin.from("audit_logs").insert({
      actor_id: actorId, action, entity_type: "PROFILE", entity_id: entityId, details,
    });
    if (error) console.error("AUDIT_WRITE_FAILED", { code: error.code, message: error.message });
  } catch (error) {
    console.error("AUDIT_WRITE_EXCEPTION", String(error));
  }
}

async function activeAdminCount(admin: SupabaseClient): Promise<number> {
  const { count, error } = await admin.from("profiles")
    .select("id", { count: "exact", head: true })
    .eq("role", "ADMIN").eq("is_active", true);
  if (error) throw new Error("Could not verify the active administrator count.");
  return count ?? 0;
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (req.method !== "POST") return json({ error: "Method not allowed." }, 405);

  const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
  const serviceRoleKey = getSecretKey();
  if (!supabaseUrl || !serviceRoleKey) {
    console.error("SERVER_CONFIG_MISSING", {
      hasSupabaseUrl: Boolean(supabaseUrl),
      hasLegacyServiceRoleKey: Boolean(Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")),
      hasSecretKeys: Boolean(Deno.env.get("SUPABASE_SECRET_KEYS")),
    });
    return json({ error: "User-management server configuration is incomplete. Check Edge Function secrets." }, 500);
  }

  const authorization = req.headers.get("Authorization") ?? "";
  const tokenMatch = authorization.match(/^Bearer\s+(.+)$/i);
  if (!tokenMatch) return json({ error: "Sign in again to continue." }, 401);

  const admin = createClient(supabaseUrl, serviceRoleKey, {
    auth: { autoRefreshToken: false, persistSession: false },
  });

  const { data: authData, error: authError } = await admin.auth.getUser(tokenMatch[1]);
  if (authError || !authData.user) {
    console.warn("CALLER_AUTH_REJECTED", { message: authError?.message ?? "No user" });
    return json({ error: "Your session is invalid or expired. Sign in again." }, 401);
  }

  const callerId = authData.user.id;
  const { data: callerProfile, error: profileError } = await admin.from("profiles")
    .select("id,role,is_active").eq("id", callerId).maybeSingle();
  if (profileError || !callerProfile || !callerProfile.is_active || callerProfile.role !== "ADMIN") {
    console.warn("CALLER_NOT_ADMIN", { callerId, profileError: profileError?.message ?? null });
    return json({ error: "Only an active administrator can manage staff accounts." }, 403);
  }

  let body: Record<string, unknown>;
  try { body = await req.json(); }
  catch (_error) { return json({ error: "Request body must be valid JSON." }, 400); }

  const action = cleanText(body.action, 30);

  if (action === "list") {
    const { data, error } = await admin.from("profiles")
      .select("id,email,full_name,role,is_active,created_at")
      .order("created_at", { ascending: false });
    if (error) {
      console.error("USER_LIST_FAILED", { code: error.code, message: error.message });
      return json({ error: "Could not load staff accounts." }, 500);
    }
    return json({ ok: true, users: data ?? [] });
  }

  if (action === "create") {
    const fullName = cleanText(body.fullName, 100);
    const email = cleanText(body.email, 254).toLowerCase();
    const password = typeof body.password === "string" ? body.password : "";
    const role = cleanText(body.role, 20).toUpperCase();

    if (fullName.length < 2) return json({ error: "Full name must contain at least 2 characters." }, 400);
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) return json({ error: "Enter a valid email address." }, 400);
    if (password.length < 10 || password.length > 128) return json({ error: "Temporary password must be between 10 and 128 characters." }, 400);
    if (!allowedRoles.has(role)) return json({ error: "Choose a valid staff role." }, 400);

    console.log("USER_CREATE_STARTED", { actorId: callerId, requestedRole: role });
    const { data: created, error: createError } = await admin.auth.admin.createUser({
      email, password, email_confirm: true, user_metadata: { full_name: fullName },
    });
    if (createError || !created.user) {
      console.error("AUTH_USER_CREATE_FAILED", { message: createError?.message ?? "Auth returned no user" });
      const message = createError?.message ?? "The account could not be created.";
      const conflict = /already|registered|exists/i.test(message);
      return json({ error: conflict ? "An account with this email address already exists." : message }, conflict ? 409 : 400);
    }

    const newUserId = created.user.id;
    const { data: profile, error: updateError } = await admin.from("profiles")
      .update({ full_name: fullName, role, is_active: true })
      .eq("id", newUserId)
      .select("id,email,full_name,role,is_active,created_at")
      .maybeSingle();

    if (updateError || !profile) {
      console.error("PROFILE_PROVISION_FAILED", { userId: newUserId, code: updateError?.code ?? null, message: updateError?.message ?? "Profile update returned no row" });
      const { error: rollbackError } = await admin.auth.admin.deleteUser(newUserId);
      if (rollbackError) console.error("AUTH_ROLLBACK_FAILED", { userId: newUserId, message: rollbackError.message });
      return json({ error: "The Auth account was created, but its staff profile could not be provisioned. The operation was rolled back where possible. Check the function logs before retrying." }, 500);
    }

    // Verify the account and profile can both be retrieved before reporting success.
    const { data: verifiedAuth, error: verifyAuthError } = await admin.auth.admin.getUserById(newUserId);
    const { data: verifiedProfile, error: verifyProfileError } = await admin.from("profiles")
      .select("id,email,full_name,role,is_active,created_at").eq("id", newUserId).maybeSingle();

    if (verifyAuthError || !verifiedAuth.user || verifyProfileError || !verifiedProfile
        || verifiedProfile.id !== newUserId || verifiedProfile.email?.toLowerCase() !== email
        || verifiedProfile.full_name !== fullName || verifiedProfile.role !== role || !verifiedProfile.is_active) {
      console.error("USER_CREATE_VERIFICATION_FAILED", {
        userId: newUserId,
        authError: verifyAuthError?.message ?? null,
        profileError: verifyProfileError?.message ?? null,
        profileFound: Boolean(verifiedProfile),
      });
      const { error: rollbackError } = await admin.auth.admin.deleteUser(newUserId);
      if (rollbackError) console.error("AUTH_ROLLBACK_FAILED", { userId: newUserId, message: rollbackError.message });
      return json({ error: "Supabase could not verify the new Auth account and matching staff profile. No success was reported. Check the Edge Function logs." }, 500);
    }

    await writeAudit(admin, callerId, "USER_CREATED", newUserId, { assigned_role: role });
    console.log("USER_CREATE_COMPLETE", { actorId: callerId, userId: newUserId, assignedRole: role });
    return json({ ok: true, user: verifiedProfile }, 201);
  }

  if (action === "set_active") {
    const userId = cleanText(body.userId, 64);
    const active = body.active;
    if (!/^[0-9a-f-]{36}$/i.test(userId) || typeof active !== "boolean") return json({ error: "A valid staff account and account status are required." }, 400);
    if (userId === callerId && active === false) return json({ error: "You cannot disable your own administrator account." }, 400);
    const { data: target, error: targetError } = await admin.from("profiles").select("id,role,is_active").eq("id", userId).maybeSingle();
    if (targetError || !target) return json({ error: "The selected staff account was not found." }, 404);
    if (!active && target.role === "ADMIN" && target.is_active && await activeAdminCount(admin) <= 1) return json({ error: "You cannot disable the last active administrator." }, 409);
    const { error } = await admin.from("profiles").update({ is_active: active }).eq("id", userId);
    if (error) {
      console.error("USER_STATUS_UPDATE_FAILED", { userId, code: error.code, message: error.message });
      return json({ error: "The account status could not be updated." }, 500);
    }
    await writeAudit(admin, callerId, active ? "USER_ENABLED" : "USER_DISABLED", userId, { role: target.role });
    return json({ ok: true });
  }

  if (action === "set_role") {
    const userId = cleanText(body.userId, 64);
    const role = cleanText(body.role, 20).toUpperCase();
    if (!/^[0-9a-f-]{36}$/i.test(userId) || !allowedRoles.has(role)) return json({ error: "A valid staff account and access role are required." }, 400);
    if (userId === callerId && role !== "ADMIN") return json({ error: "You cannot remove your own administrator role." }, 400);
    const { data: target, error: targetError } = await admin.from("profiles").select("id,role,is_active").eq("id", userId).maybeSingle();
    if (targetError || !target) return json({ error: "The selected staff account was not found." }, 404);
    if (target.role === "ADMIN" && target.is_active && role !== "ADMIN" && await activeAdminCount(admin) <= 1) return json({ error: "You cannot demote the last active administrator." }, 409);
    const { error } = await admin.from("profiles").update({ role }).eq("id", userId);
    if (error) {
      console.error("USER_ROLE_UPDATE_FAILED", { userId, code: error.code, message: error.message });
      return json({ error: "The staff role could not be updated." }, 500);
    }
    await writeAudit(admin, callerId, "USER_ROLE_UPDATED", userId, { old_role: target.role, new_role: role });
    return json({ ok: true });
  }

  return json({ error: "Unsupported user-management action." }, 400);
});
