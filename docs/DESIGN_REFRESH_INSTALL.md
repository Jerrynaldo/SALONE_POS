# Installing the SALONE-POS Design Refresh

1. Close the running SALONE-POS window.
2. Extract the patch ZIP into the existing `SALONE-POS` project root.
3. When Windows asks, choose **Replace the files in the destination**.
4. Return to IntelliJ IDEA and allow Maven to reload the project.
5. Run `src/main/java/com/salonepos/Main.java`.

The patch does not include or replace `pom.xml`, your environment variables, SQL files, Supabase project settings, or database contents.

## First visual checks
- The login screen should use the split emerald/white layout.
- After sign-in, the left sidebar should show the SALONE-POS monogram, grouped navigation and active-page highlight.
- Navigating between pages should show a short fade-in.
- The dashboard and reports should show honest waiting states rather than fabricated sales numbers.
- The POS should show a product selector on the left and basket on the right.

If Maven reports a compile error, copy the complete first error block from IntelliJ's Build output. Do not manually change dependency versions to work around it.
