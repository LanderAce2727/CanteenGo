# Independent source fixtures

These files are synthetic demonstrations only. They are not reports exported from
the CanteenGo database and must not be imported into production.

- supplier.csv: independent delivery records; delivery_id is a stable idempotency key,
  sku maps to an existing food ID, servings is an integer stock increment.
- counter-sales.xml: independent point-of-sale cash transactions; sale id is a stable
  idempotency key, sku maps to an existing food, quantity decrements stock,
  unit_price maps Philippine pesos to exact centavos, sold_at requires a timezone.
- ../menu_provider/catalog.json: a separate provider-owned catalog snapshot of the
  existing sample canteen menu; sku/title/category/price are normalized into staging.
  Catalog synchronization never edits the internal foods table.

Sign CSV/XML through canteengo.source_bundle and import within five minutes. Do not
reuse IDs for changed deliveries/sales. The raw files deliberately have no secrets
or precomputed signatures. See ../docs/TECHNICAL_SETUP.md for contracts and commands.
