import json
import os

_DATA_DIR = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "data")
VEHICLE_FILE = os.path.join(_DATA_DIR, "VEHICLE")
RULES_FILE = os.path.join(_DATA_DIR, "rules.json")

VEHICLES = {
    "veloz_2015": dict(
        name="Toyota Veloz 1.5 (2015)",
        type="car",
        fuel_price=10000,
        fuel_efficiency=12.0,
        service_per_km=600,
        reposition_km=12.0,
    ),
    "avanza_2012": dict(
        name="Toyota Avanza 1.3 G (2012)",
        type="car",
        fuel_price=10000,
        fuel_efficiency=11.0,
        service_per_km=650,
        reposition_km=12.0,
    ),
    "ertiga_2019": dict(
        name="Suzuki Ertiga (2019)",
        type="car",
        fuel_price=10000,
        fuel_efficiency=14.5,
        service_per_km=550,
        reposition_km=12.0,
    ),
    "brio_2018": dict(
        name="Honda Brio Satya (2018)",
        type="car",
        fuel_price=10000,
        fuel_efficiency=16.0,
        service_per_km=450,
        reposition_km=12.0,
    ),
    "xpander_2021": dict(
        name="Mitsubishi Xpander (2021)",
        type="car",
        fuel_price=10000,
        fuel_efficiency=12.5,
        service_per_km=600,
        reposition_km=12.0,
    ),
    "beat_motor": dict(
        name="Honda BeAT (Motor)",
        type="bike",
        fuel_price=10000,
        fuel_efficiency=45.0,
        service_per_km=250,
        reposition_km=10.0,
    ),
}

ACTIVE_VEHICLE = "veloz_2015"

RULES = dict(
    commission=0.08,
    min_profit=15000,
    min_hourly=28000,
    min_dropoff_car=5.0,
    min_dropoff_goods=9.0,
    max_pickup_ratio=0.5,
    super_short_km=8.0,
    high_profit_override=35000,
    high_hourly_override=40000,
    city_speed_kmh=30.0,
)


def _load_user_overrides():
    """Baca konfigurasi per-driver dari folder data/ (sekali saat import).

    - data/VEHICLE   : satu baris kode kendaraan, mis. "beat_motor"
    - data/rules.json: override aturan sortir per daerah, mis.
                       {"min_dropoff_goods": 7.0, "city_speed_kmh": 25.0}
    Nilai yang tidak dikenal / salah tipe diabaikan dengan aman.
    """
    global ACTIVE_VEHICLE
    try:
        if os.path.exists(VEHICLE_FILE):
            code = open(VEHICLE_FILE, "r").read().strip().lower()
            if code in VEHICLES:
                ACTIVE_VEHICLE = code
    except Exception:
        pass
    try:
        if os.path.exists(RULES_FILE):
            with open(RULES_FILE, "r") as f:
                over = json.load(f)
            if isinstance(over, dict):
                for key, val in over.items():
                    if key in RULES and isinstance(val, (int, float)) and not isinstance(val, bool):
                        RULES[key] = val
    except Exception:
        pass


_load_user_overrides()
