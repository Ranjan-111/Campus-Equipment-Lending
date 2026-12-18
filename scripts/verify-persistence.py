#!/usr/bin/env python3
"""Start the packaged API twice against one temporary file database; assert durability."""
import json
import os
from pathlib import Path
import socket
import subprocess
import tempfile
import time
from urllib.error import URLError
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parents[1]
JAR = ROOT / 'target/campus-equipment-lending-0.0.1-SNAPSHOT.jar'


def request(base, method, path, body=None):
    payload = None if body is None else json.dumps(body).encode()
    req = Request(base + path, data=payload, method=method,
                  headers={'Content-Type': 'application/json'})
    with urlopen(req, timeout=5) as response:
        return response.status, json.load(response)


def start(directory, base, port, log):
    env = dict(os.environ, PORT=str(port),
               DB_URL='jdbc:h2:file:' + str(directory / 'lending'))
    process = subprocess.Popen(['java', '-jar', str(JAR)], cwd=ROOT, env=env,
                               stdout=log, stderr=subprocess.STDOUT)
    for _ in range(120):
        if process.poll() is not None:
            raise RuntimeError('Application exited; see server logs')
        try:
            request(base, 'GET', '/api/profiles')
            return process
        except (URLError, TimeoutError):
            time.sleep(0.5)
    process.terminate()
    process.wait(timeout=20)
    raise RuntimeError('Application did not start within 60 seconds')


def stop(process):
    process.terminate()
    try:
        process.wait(timeout=20)
    except subprocess.TimeoutExpired:
        process.kill()
        process.wait()


def main():
    if not JAR.exists():
        raise SystemExit('Build first: ./mvnw verify')
    with socket.socket() as sock:
        sock.bind(('127.0.0.1', 0))
        port = sock.getsockname()[1]
    base = f'http://127.0.0.1:{port}'
    evidence = ROOT / 'docs/verification-results.json'
    with tempfile.TemporaryDirectory(prefix='lab02-') as tmp:
        directory = Path(tmp)
        with (directory / 'server.log').open('w+') as log:
            process = start(directory, base, port, log)
            try:
                status, owner = request(base, 'POST', '/api/profiles', {
                    'name': 'Media Lab Lending Desk', 'email': 'media-desk@example.test',
                    'summary': 'Camera and audio equipment', 'tags': ['media']})
                assert status == 201
                status, item = request(base, 'POST', '/api/listings', {
                    'name': 'Camera CAM-014',
                    'description': 'Mirrorless camera kit with battery and bag',
                    'tags': ['camera'], 'ownerId': owner['id']})
                assert status == 201
                assert request(base, 'GET', '/api/profiles/search?tag=mEdIa')[1] == [owner]
                assert request(base, 'GET', '/api/listings/search?tag=cAmErA')[1] == [item]
                assert request(base, 'GET', f"/api/listings/by-owner/{owner['id']}")[1] == [item]
            finally:
                stop(process)
            process = start(directory, base, port, log)
            try:
                assert request(base, 'GET', f"/api/profiles/{owner['id']}")[1] == owner
                assert request(base, 'GET', f"/api/listings/{item['id']}")[1] == item
                assert request(base, 'GET', f"/api/listings/by-owner/{owner['id']}")[1] == [item]
            finally:
                stop(process)
            evidence.write_text(json.dumps({
                'result': 'PASS', 'database': 'H2 file database in isolated temporary directory',
                'checks': ['Created sample desk and Camera CAM-014 via HTTP (201)',
                           'Mixed-case complete-tag searches passed',
                           'Owner listing lookup passed',
                           'Stopped the JVM and restarted with the same database',
                           'Both records, generated IDs, tags and owner relationship survived'],
                'profile': owner, 'listing': item
            }, indent=2) + '\n')
    print('PASS: HTTP sample flow and persistence across a complete JVM restart.')
    print('Evidence:', evidence)


if __name__ == '__main__':
    main()
