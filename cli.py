#!/usr/bin/env python3
import sys
import os
import re
import argparse

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "core"))

from engine import (
    evaluate_order, evaluate_route, format_result,
    cost_per_km, get_vehicle, normalize_district
)
from vehicles import VEHICLES
from districts import DISTRICTS


def status():
    """Status daemon: hidup/mati, PID, aplikasi, log terakhir."""
    import os
    import time
    base = os.path.dirname(os.path.abspath(__file__))
    data = os.path.join(base, "data")
    running = os.path.join(data, "RUNNING")
    pidfile = os.path.join(data, "watcher.pid")
    print("=== STATUS SORTIR ===")
    print("RUNNING flag : %s" % ("ada" if os.path.exists(running) else "tidak ada"))
    pid = None
    try:
        pid = int(open(pidfile).read().strip())
    except Exception:
        pass
    if pid:
        alive = os.path.exists("/proc/%d" % pid)
        print("watcher PID  : %d (%s)" % (pid, "hidup" if alive else "MATI"))
    else:
        print("watcher PID  : -")
    apps = os.path.join(data, "ENABLED_APPS")
    if os.path.exists(apps):
        print("aplikasi     : %s" % open(apps).read().strip())
    for nama in ("decisions.log", "watchdog.log"):
        f = os.path.join(data, nama)
        if os.path.exists(f):
            baris = open(f).read().strip().split("\n")[-3:]
            print("--- %s (3 terakhir) ---" % nama)
            for b in baris:
                if b:
                    print("  " + b)


def main():
    ap = argparse.ArgumentParser(description="Ride-hailing order filter")
    ap.add_argument("numbers", nargs="*", type=float)
    ap.add_argument("--goods", action="store_true")
    ap.add_argument("--vehicle", default=None)
    ap.add_argument("--vehicles", action="store_true")
    ap.add_argument("--status", action="store_true", help="status daemon pemantau")
    ap.add_argument("--route", nargs=4, metavar=("CURRENT_POS", "ORIGIN", "DEST", "FARE"))
    args = ap.parse_args()

    if args.status:
        status()
        return

    if args.vehicles:
        print("Available vehicles:")
        for code, v in VEHICLES.items():
            cpk = v["fuel_price"] / v["fuel_efficiency"] + v["service_per_km"]
            print(f"  {code:16s} {v['name']:34s} Rp{cpk:,.0f}/km")
        return

    v = get_vehicle(args.vehicle)
    print(f"Vehicle: {v['name']} | Operating cost Rp{cost_per_km(v):,.0f}/km")

    if args.route:
        pos_key = normalize_district(args.route[0])
        pos = DISTRICTS.get(pos_key) if pos_key else None
        if not pos:
            print(f"Error: position '{args.route[0]}' not found in core/districts.py")
            return
        clean_fare = int(re.sub(r"\D", "", args.route[3]) or "0")
        res = evaluate_route(
            pos, args.route[1], args.route[2], clean_fare,
            "goods" if args.goods else "passenger", args.vehicle
        )
        print(format_result(res, f"{args.route[1]} > {args.route[2]}"))
        if res.get("ok"):
            print(f"  pickup {res['pickup_km']:.1f} km | dropoff {res['dropoff_km']:.1f} km | "
                  f"{res['minutes']:.0f} min | cost Rp{res['cost']:,.0f}")
        return

    if len(args.numbers) < 3:
        ap.print_help()
        return

    p_km, d_km, fare = args.numbers[:3]
    fare = int(fare)
    res = evaluate_order(p_km, d_km, fare, "goods" if args.goods else "passenger", args.vehicle)
    print(format_result(res, f"pickup {p_km} dropoff {d_km} Rp{fare:,.0f}"))
    print(f"  net payout Rp{res['net_payout']:,.0f} − cost Rp{res['cost']:,.0f} = profit Rp{res['profit']:,.0f}")
    print(f"  duration {res['minutes']:.0f} min -> Rp{res['hourly_rate']:,.0f}/hr")
    print(f"  VERDICT: {'TAKE' if res['take'] else 'REJECT'}")


if __name__ == "__main__":
    main()
