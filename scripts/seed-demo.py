#!/usr/bin/env python3
"""Create the lab sample through the API; reuse it when the email already exists."""
import json
import sys
from urllib.request import Request, urlopen

base = sys.argv[1].rstrip('/') if len(sys.argv) > 1 else 'http://localhost:8080'


def call(method, path, body=None):
    request = Request(base + path, method=method,
                      data=None if body is None else json.dumps(body).encode(),
                      headers={'Content-Type': 'application/json'})
    with urlopen(request, timeout=10) as response:
        return json.load(response)


owners = call('GET', '/api/profiles')
owner = next((p for p in owners if p['email'] == 'media-desk@example.test'), None)
if owner is None:
    owner = call('POST', '/api/profiles', {
        'name': 'Media Lab Lending Desk', 'email': 'media-desk@example.test',
        'summary': 'Camera and audio equipment', 'tags': ['media']})
items = call('GET', f"/api/listings/by-owner/{owner['id']}")
item = next((i for i in items if i['name'] == 'Camera CAM-014'), None)
if item is None:
    item = call('POST', '/api/listings', {
        'name': 'Camera CAM-014', 'description': 'Mirrorless camera kit with battery and bag',
        'tags': ['camera'], 'ownerId': owner['id']})
print(json.dumps({'profile': owner, 'listing': item}, indent=2))
