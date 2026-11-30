import argparse
import asyncio
import getpass
import json
import sys

import aiohttp

from tuya_mobile import TuyaMobileAppProfile, TuyaPasswordClient
from tuya_mobile.errors import TuyaMobileApiError, TuyaMobileError, TuyaMobileTransportError

LSC_SMART_CONNECT = TuyaMobileAppProfile(
    name="LSC Smart Connect",
    app_id="ufhnhpkh9np8t3rs9qda",
    app_secret="4c93vt3cm87a4wdgwas8hgvnhcdtt8xy",
    cert_sha256_hex="282366B3FDB7558163B8FD7102DA3F3EF48DE9BC660693FB19C78BCF5D1A3B26",
    app_key="qmcy7pp5kafkdgq8cp3n45eqcrpwu5ng",
    package="com.lscsmartconnection.smart",
    app_version="2.0.7",
    ttid="sdk_international@ufhnhpkh9np8t3rs9qda",
    sdk_version="7.7.0",
    device_core_version="7.7.0",
    os_system="14",
    platform="Pixel 7",
    channel="oem",
    app_rn_version="",
    et="3",
    business_domain="",
    endpoints=("https://a1.tuyaeu.com/api.json",),
)


def to_import_device(device_id, local_key, name, product_id=None):
    entry = {
        "id": str(device_id),
        "name": str(name) if name else str(device_id),
        "localKey": str(local_key),
    }
    if product_id:
        entry["productId"] = str(product_id)
    return entry


def devices_from_local_keys(records):
    return [
        to_import_device(record.get("device_id"), record.get("local_key"), record.get("name"))
        for record in records
    ]


async def devices_from_location_walk(client):
    homes = await client._call("m.life.home.space.list", {})
    gids = {
        str(value)
        for value in _walk_values(homes, ("gid", "groupId", "homeId"))
        if value
    }
    devices = []
    for gid in gids:
        home = await client._call("m.life.location.get", {"gid": gid}, version="3.4")
        for entry in _walk_dicts(home):
            device_id = entry.get("devId") or entry.get("deviceId")
            local_key = entry.get("localKey") or entry.get("local_key")
            if device_id and local_key:
                devices.append(
                    to_import_device(device_id, local_key, entry.get("name"), entry.get("productId"))
                )
    seen = set()
    unique = []
    for device in devices:
        if device["id"] in seen:
            continue
        seen.add(device["id"])
        unique.append(device)
    return unique


def _walk_values(value, keys):
    if isinstance(value, dict):
        for key in keys:
            if key in value:
                yield value[key]
        for child in value.values():
            yield from _walk_values(child, keys)
    elif isinstance(value, list):
        for child in value:
            yield from _walk_values(child, keys)


def _walk_dicts(value):
    if isinstance(value, dict):
        yield value
        for child in value.values():
            yield from _walk_dicts(child)
    elif isinstance(value, list):
        for child in value:
            yield from _walk_dicts(child)


async def fetch_devices(username, password, country_code):
    async with aiohttp.ClientSession() as session:
        client = TuyaPasswordClient(LSC_SMART_CONNECT, session, username=username)
        await client.login_with_password(password, country_code=country_code)
        try:
            records = await client.get_local_keys([])
            devices = devices_from_local_keys(records)
        except (TuyaMobileApiError, TuyaMobileTransportError, RuntimeError):
            devices = await devices_from_location_walk(client)
        return devices


def main():
    parser = argparse.ArgumentParser(
        description=(
            "Export every device with its local key from an LSC Smart Connect "
            "account into a JSON file the LSC Native app can import."
        )
    )
    parser.add_argument("--username", required=True, help="account email address or phone number")
    parser.add_argument("--country-code", default="31", help="phone country code, default 31")
    parser.add_argument("--out", default="devices.json", help="output path, default devices.json")
    parser.add_argument("--password", help="account password, omit to be prompted")
    args = parser.parse_args()

    password = args.password or getpass.getpass("LSC Smart Connect password: ")
    try:
        devices = asyncio.run(fetch_devices(args.username, password, args.country_code))
    except TuyaMobileError as error:
        sys.exit(f"Export failed: {error}")

    if not devices:
        sys.exit("Export failed: the account has no devices with local keys.")

    payload = {"devices": devices}
    with open(args.out, "w", encoding="utf-8") as handle:
        json.dump(payload, handle, indent=2, ensure_ascii=False)
        handle.write("\n")
    print(f"Wrote {len(devices)} device(s) to {args.out}.")
    print("Open the app, choose Add device, then Import from a file, and pick this file.")
    print("Run a scan afterwards so the app learns each device address.")


if __name__ == "__main__":
    main()
