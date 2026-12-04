# Requirements Traceability Matrix — SALONE POS

| Brief requirement | Implementation | Module | Priority | Completion evidence |
|---|---|---|---|---|
| Java Swing framework | Swing frames, panels, tables, forms | UI | Must | App launches with Swing |
| Multiple event listeners | ActionListener, Document/Item listener extension points and key bindings | UI/events | Must | Demonstrable interactive controls |
| At least six Swing components | JButton, JTextField, JPasswordField, JComboBox, JTable, JLabel, JScrollPane, JOptionPane | UI | Must | Source inspection/demo |
| At least two layout managers | BorderLayout, GridLayout, FlowLayout, GridBagLayout, BoxLayout | UI | Must | Resizable screens |
| Inheritance | BasePanel extended by feature panels | Components/views | Must | Class hierarchy |
| Polymorphism | Overridden pageTitle and role-specific service permissions | Views/security | Must | Runtime behaviour |
| Accessibility | Labels, keyboard focus, accessible names to be refined on controls | UI | Must | Keyboard/manual test |
| Persistent storage | Supabase PostgreSQL via Auth + PostgREST | Data | Must | Data persists after restart |
| DPG alignment | Open-source license, modularity, accessibility, documentation | Project | Must | README/LICENSE/GitHub |
| Retail POS domain | Products, cart, checkout, receipts, inventory | POS | Must | End-to-end sale |
| Individual presentation | Demo script and user guide | Docs | Must | Live demonstration |

## Scope assumptions
This project uses the Retail Point-of-Sale domain, as selected during prior planning. The first release supports one shop/location and NLE currency display. Multi-branch inventory, tax integration, offline-first synchronization and payment-gateway settlement are future scope unless the lecturer requests them.
