# SALONE-POS Visual Refresh

## Reference interpretation
The Pinterest reference is used as a visual direction, not as a brand or screen-for-screen copy. The refresh translates its clean retail analytics aesthetic into a desktop point-of-sale application.

## Design language
- **Canvas:** soft neutral grey-green (`#F4F6F5`).
- **Surfaces:** white cards with subtle cool-green borders and generous padding.
- **Primary accent:** deep emerald (`#074D36`) with a darker forest-green login hero.
- **Typography:** clear hierarchy; strong page titles, small uppercase section labels, quiet secondary copy.
- **Navigation:** fixed white sidebar, grouped sections, active item in emerald, compact role and profile block.
- **Controls:** rounded primary and secondary actions, comfortable field heights, simplified tables.

## Motion
- Sign-in panel fades into view on launch.
- Main workspace pages use a brief fade transition when navigating.
- Motion is deliberately subtle so it does not slow down cashier workflows or distract during checkout.

## Page direction
- **Sign-in:** split composition with a forest-green brand panel and focused white authentication form.
- **Dashboard:** four operational metric cards, two insight cards, and a recent-activity section.
- **Products / Inventory / Sales History / User Management:** consistent white work surfaces, refined data tables, and clear action toolbars.
- **Point of Sale:** two-column cashier workflow with a product selection panel and a basket/checkout panel.
- **Reports:** summary cards and a chart workspace.

## Data integrity note
The dashboard and report cards intentionally display em dashes and clear waiting states while their protected aggregate queries are not yet connected. The interface must not use invented sales values or demo statistics as if they were live business data.

## Brand note
A lightweight SALONE-POS monogram is drawn in Java so the application has a temporary cohesive identity without relying on a third-party logo. It can be replaced later with the final approved brand artwork.

## Implementation boundary
This refresh changes Swing presentation only. It does not change Supabase schema, authentication, checkout rules, product persistence, RLS policies, or user provisioning. Those features remain separate functional workstreams and must be verified independently.
