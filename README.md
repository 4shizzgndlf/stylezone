# stylezone
A webshop and bookingsystem for my local barber

## Kortbetaling med Stripe Checkout

Shoppen bruger DKK og afhentning i salonen. Varer og priser kommer fra
`Product.CATALOG`. Gennemgå eksempelvarerne og priserne inden lancering.

1. Start i en Stripe-sandbox. Angiv miljøvariablerne i IntelliJ under
   Run → Edit Configurations. Gem aldrig nøgler i Git eller frontendkode.
   - `STRIPE_SECRET_KEY` er en begrænset servernøgle med skriveadgang til
     Checkout Sessions. Aktivér kort i Stripes betalingsindstillinger.
   - `STYLEZONE_BASE_URL` er butikkens offentlige HTTPS-adresse uden afsluttende
     skråstreg. Lokalt bruges som standard http://localhost:8080.
   - Lokalt på denne Windows-pc kan `STRIPE_WEBHOOK_SECRET` stå tom.
     Med en sandbox-nøgle og `http://localhost:8080` starter appen Stripe CLI
     fra `%LOCALAPPDATA%\Stylezone\stripe-cli-1.57.0\stripe.exe` og henter
     signeringshemmeligheden i hukommelsen. CLI-adgang skal være tilladt.
     Livebetaling er deaktiveret på localhost.
2. På en offentlig server skal du sætte `STRIPE_WEBHOOK_SECRET` til
   signeringshemmeligheden for et event-endpoint på `/stripe/webhook` med samme API-version som
   stripe-java 35.0.0 (2026-12-16.endive). Vælg
   `checkout.session.completed`, `checkout.session.async_payment_succeeded`,
   `checkout.session.async_payment_failed` og `checkout.session.expired`.
   Ved manuel lokal opsætning på andre maskiner kan Stripe CLI videresende sandbox-events med
   `stripe listen --forward-to localhost:8080/stripe/webhook`.
   Brug da signeringshemmeligheden fra CLI-sessionen.
3. Genstart applikationen. Gennemfør et sandbox-køb fra `/shop`, og kontrollér
   at `shop_orders.payment_status` skifter fra `pending` til `paid` via webhooken.
   Test også annullering. Kun betalte ordrer skal udleveres.
4. Ved lancering bruges den valgte Stylezone-konto med egen live-nøgle, HTTPS-adresse
   og tilhørende live-webhook. Tjek firmanavn og kontaktoplysninger hos Stripe.

## Admin setup

Use the existing MySQL schema with a unique username and a password column
that can store at least 60 characters. In IntelliJ, open Run > Edit Configurations
and edit the environment variables for StylezoneApplication.

- For an existing account with a BCrypt password, set `STYLEZONE_ADMIN_ID` to
  its numeric user ID. This takes precedence and disables account creation.
- To seed an account, leave the ID unset and set `STYLEZONE_ADMIN_PASSWORD`
  to a private password. The default login is `Admin`. Override the name and
  email with `STYLEZONE_ADMIN_USERNAME` and `STYLEZONE_ADMIN_EMAIL` if needed.

Restart and sign in at `/login`. Keep the seed settings across restarts or
switch to the created user's ID. Existing accounts are never overwritten.
Without an explicit ID, an existing account must match the configured BCrypt
password check to receive admin access. Plaintext rows require migration first.
