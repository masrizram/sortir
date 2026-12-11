#!/usr/bin/env python3
import math
import re
import sys
import os

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from vehicles import VEHICLES, ACTIVE_VEHICLE, RULES
from districts import DISTRICTS, ALIASES

_ALIASES_SORTED = sorted(ALIASES.items(), key=lambda x: len(x[0]), reverse=True)
_DISTRICTS_SORTED = sorted(DISTRICTS.keys(), key=len, reverse=True)


def get_vehicle(code=None):
    return VEHICLES[code or ACTIVE_VEHICLE]


def cost_per_km(v=None):
    v = v or get_vehicle()
    return v["fuel_price"] / v["fuel_efficiency"] + v["service_per_km"]


def reposition_cost(v=None):
    v = v or get_vehicle()
    return v["reposition_km"] * cost_per_km(v)


def haversine_km(coord_a, coord_b):
    R = 6371.0
    lat1, lon1 = coord_a
    lat2, lon2 = coord_b
    dlat = math.radians(lat2 - lat1)
    dlon = math.radians(lon2 - lon1)
    h = (math.sin(dlat / 2) ** 2
         + math.cos(math.radians(lat1)) * math.cos(math.radians(lat2)) * math.sin(dlon / 2) ** 2)
    return 2 * R * math.asin(math.sqrt(h))


def road_distance_km(coord_a, coord_b, detour_factor=1.3):
    return haversine_km(coord_a, coord_b) * detour_factor


def normalize_district(raw_text):
    if not raw_text:
        return None
    low = re.sub(r"\s+", " ", raw_text.lower()).strip()
    for alias, target in _ALIASES_SORTED:
        if alias in low:
            return target
    compact = re.sub(r"[^a-z0-9_]", "", low)
    for key in _DISTRICTS_SORTED:
        if key.replace(" ", "") in compact:
            return key
    return None


def evaluate_order(pickup_km, dropoff_km, fare, order_type="goods", vehicle_code=None):
    v = get_vehicle(vehicle_code)
    R = RULES
    cpk = cost_per_km(v)

    # Validasi input: jarak & fare harus non-negatif dan masuk akal.
    if pickup_km < 0 or dropoff_km < 0:
        return dict(ok=False, reason="invalid input: distance cannot be negative")
    if fare <= 0:
        return dict(ok=False, reason="invalid input: fare must be positive")
    if pickup_km + dropoff_km > 500:
        return dict(ok=False, reason="invalid input: total distance exceeds 500 km")

    net_payout = fare * (1 - R["commission"])
    total_km = pickup_km + dropoff_km
    trip_cost = total_km * cpk
    profit = net_payout - trip_cost
    duration_min = total_km / R["city_speed_kmh"] * 60
    hourly_rate = profit / (duration_min / 60) if duration_min else 0

    min_dropoff = R["min_dropoff_goods"] if order_type == "goods" else R["min_dropoff_car"]
    reasons = []

    super_short = (
        total_km <= R["super_short_km"]
        and pickup_km <= dropoff_km * 1.5
        and profit >= R["min_profit"]
    )
    high_value = (
        profit >= R["high_profit_override"]
        and hourly_rate >= R["high_hourly_override"]
        and pickup_km <= dropoff_km
    )

    if not super_short:
        if dropoff_km < min_dropoff:
            reasons.append(f"dropoff {dropoff_km:.1f}km < {min_dropoff}km")
        if not high_value and pickup_km > dropoff_km * R["max_pickup_ratio"]:
            reasons.append(f"pickup {pickup_km:.1f}km > {R['max_pickup_ratio']*100:.0f}% dropoff")

    if profit < R["min_profit"]:
        reasons.append(f"profit Rp{profit:,.0f} < Rp{R['min_profit']:,}")
    if hourly_rate < R["min_hourly"]:
        reasons.append(f"Rp{hourly_rate:,.0f}/hr < Rp{R['min_hourly']:,}")

    return dict(
        ok=True,
        take=not reasons,
        reasons=reasons,
        fare=fare,
        net_payout=net_payout,
        cost=trip_cost,
        profit=profit,
        pickup_km=pickup_km,
        dropoff_km=dropoff_km,
        total_km=total_km,
        minutes=duration_min,
        hourly_rate=hourly_rate,
    )


def evaluate_route(driver_pos, origin_text, dest_text, fare, order_type="goods", vehicle_code=None, detour_factor=1.3):
    orig_key = normalize_district(origin_text)
    dest_key = normalize_district(dest_text)
    if not (orig_key and dest_key):
        missing = [x for x, k in ((origin_text, orig_key), (dest_text, dest_key)) if not k]
        return dict(
            ok=False,
            reason=f"unknown district: {', '.join(missing)}",
            missing_districts=missing,
        )
    p_km = road_distance_km(driver_pos, DISTRICTS[orig_key], detour_factor)
    d_km = road_distance_km(DISTRICTS[orig_key], DISTRICTS[dest_key], detour_factor)
    res = evaluate_order(p_km, d_km, fare, order_type, vehicle_code)
    res.update(ok=True, origin=orig_key, destination=dest_key)
    return res


def parse_currency(text, allow_bare=False):
    m = re.search(r"(?:rp|idr)\s*(\d[\d.,]{3,})", text, re.I)
    if m:
        val = int(re.sub(r"\D", "", m.group(1)))
        if val >= 5000:
            return val
    if allow_bare:
        for num in re.findall(r"\b(\d{5,6})\b", text):
            val = int(num)
            if 5000 <= val <= 999000:
                return val
    return 0


def parse_screen_text(screen_text):
    flat = screen_text.replace("\n", " | ")
    low = flat.lower()
    data = dict(app=None, pickup_km=None, dropoff_km=None, fare=0, order_type="passenger")

    if "lalamove" in low or "ambil sekarang" in low or "geser untuk mengambil" in low:
        data["app"], data["order_type"] = "Lalamove", "goods"
    elif "grabtaxi" in low or "grabcar" in low or re.search(r"\bgrab\b", low):
        data["app"] = "Grab"
    elif "maxim" in low or "taxsee" in low or "minta order" in low:
        data["app"] = "Maxim"
    elif "gocar" in low or "gojek" in low or "gopartner" in low or "goride" in low:
        data["app"] = "Gojek"

    # layar Gojek Driver tidak selalu memuat kata "gojek".
    # Ciri khas layar driver: frasa status kerja/tawaran order.
    if not data["app"]:
        driversig = (
            "offline" in low or "selesaikan trip" in low
            or "terima" in low or "minta order" in low
            or "jarak perjalanan" in low or "dari lokasi jemput" in low
        )
        if driversig:
            if "minta order" in low or "jarak perjalanan" in low:
                data["app"] = "Maxim"
            elif "geser untuk mengambil" in low or "ambil sekarang" in low:
                data["app"], data["order_type"] = "Lalamove", "goods"
            else:
                data["app"] = "DriverApp"
                data["order_type"] = "passenger"

    m = re.search(r"(\d+(?:[.,]\d+)?)\s*km\s*dari\s*(?:lokasi|titik)\s*jemput", low)
    if m:
        data["pickup_km"] = float(m.group(1).replace(",", "."))
    else:
        m = re.search(r"(\d+(?:[.,]\d+)?)\s*km\s*dari", low)
        if m:
            data["pickup_km"] = float(m.group(1).replace(",", "."))

    mf = re.search(r"(?:total pendapatan|total|biaya|bayar|tarif|ongkos)[^0-9]{0,20}?(?:rp|idr)?\s*([\d.,]{4,})", low)
    data["fare"] = parse_currency("rp" + mf.group(1)) if mf else parse_currency(low, allow_bare=False)

    if data["app"] == "Lalamove":
        m = re.search(r"~\s*(\d+(?:[.,]\d+)?)\s*km\s*dari", low)
        if m:
            data["pickup_km"] = float(m.group(1).replace(",", "."))
        cleaned = re.sub(r"~?\s*\d+(?:[.,]\d+)?\s*km\s*dari[^\s|]*", "", low)
        kms = re.findall(r"(\d+(?:[.,]\d+)?)\s*km", cleaned)
        if kms:
            data["dropoff_km"] = float(kms[0].replace(",", "."))

    if data["app"] == "Maxim":
        m = re.search(
            r"(\d+(?:[.,]\d+)?)\s*km\s*\.?\s*(?:\|\s*)?jarak perjalanan"
            r"|jarak perjalanan[^0-9]{0,12}(\d+(?:[.,]\d+)?)\s*km",
            low,
        )
        if m:
            data["dropoff_km"] = float((m.group(1) or m.group(2)).replace(",", "."))
        m = re.search(r"penjemputan berada\s*(\d+(?:[.,]\d+)?)\s*km", low)
        if m:
            data["pickup_km"] = float(m.group(1).replace(",", "."))
        if data["fare"] <= 0:
            data["fare"] = parse_currency(low, allow_bare=True)

    return data


def evaluate_screen(screen_text, vehicle_code=None, default_type=None):
    parsed = parse_screen_text(screen_text)
    if not parsed["app"]:
        return dict(ok=False, reason="not a driver order screen")

    p_km, d_km, fare = parsed["pickup_km"], parsed["dropoff_km"], parsed["fare"]
    if p_km is None or fare <= 0:
        return dict(ok=False, reason="incomplete distance or fare on screen", app=parsed["app"])

    estimated = False
    if d_km is None:
        d_km = 4.0 if fare <= 18200 else 4.0 + (fare - 16600) / 4150.0
        estimated = True

    order_type = default_type or parsed["order_type"]
    res = evaluate_order(p_km, d_km, fare, order_type, vehicle_code)
    res.update(ok=True, app=parsed["app"], estimated_dropoff=estimated, order_type=order_type)
    return res


def format_result(res, label="", width=44):
    if not res.get("ok"):
        return f"{label:<{width}} MANUAL CHECK — {res['reason']}"
    verdict = "TAKE" if res["take"] else "REJECT"
    line = (
        f"{label[:width]:<{width}} {res['fare']:>7,} {res['pickup_km']:>5.1f} {res['dropoff_km']:>5.1f} "
        f"{res['profit']:>8,.0f} {res['hourly_rate']:>7,.0f}  {verdict}"
    )
    if res["reasons"]:
        line += " — " + "; ".join(res["reasons"])
    return line
