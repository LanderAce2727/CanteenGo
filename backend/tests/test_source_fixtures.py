"""Exercise the actual delivered synthetic CSV/XML, not only inline test payloads."""
from pathlib import Path
from test_technical import target, envelope, KEYS
from canteengo.imports import process
from canteengo.database import connect

def test_supplied_synthetic_sources_import_without_overwriting_prices(target):
    sources = Path(__file__).resolve().parents[2] / "integration_sources"
    with connect(target) as db:
        before = {row["id"]: (row["price_centavos"], row["stock"]) for row in db.execute("SELECT * FROM foods")}
    for filename, kind in (("supplier.csv", "supplier_csv"), ("counter-sales.xml", "counter_xml")):
        result = process(target, envelope(kind, (sources / filename).read_bytes()), KEYS)
        assert result["accepted"] == 2 and result["rejected"] == 0
    with connect(target) as db:
        after = {row["id"]: (row["price_centavos"], row["stock"]) for row in db.execute("SELECT * FROM foods")}
    assert {key: value[0] for key, value in before.items()} == {key: value[0] for key, value in after.items()}
    assert after["chicken"][1] == before["chicken"][1] + 4
    assert after["water"][1] == before["water"][1] + 8
