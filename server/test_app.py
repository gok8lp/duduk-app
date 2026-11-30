import json
import threading
import urllib.request
import urllib.error
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch
import app

class SyncFreshnessTest(unittest.TestCase):
    def test_success_records_each_source_freshness(self):
        with tempfile.TemporaryDirectory() as tmp:
            folder = Path(tmp)
            with patch.object(app, 'nazik_get', return_value='[]'), patch.object(app, 'flight_days_ayristir', return_value=[]):
                report = app.simdi_senkronla(folder)
            self.assertEqual([], report['hatalar'])
            self.assertEqual({'hakem','masa','salonlar','ankarabasket'}, set(report['kaynakGuncellemeleri']))
            self.assertEqual(report, app.json_oku(folder/'sync-status.json', {}))

    def test_failures_keep_last_success_and_archive(self):
        with tempfile.TemporaryDirectory() as tmp:
            folder = Path(tmp)
            old = {'hakem':'2026-11-01T00:00:00Z'}
            app.atomik_json_yaz(folder/'sync-status.json', {'kaynakGuncellemeleri':old})
            app.atomik_json_yaz(folder/'arsiv.json', {'maclar':{'old':{'matchNumber':'old','date':'2026-10-01'}}})
            with patch.object(app, 'nazik_get', side_effect=OSError('offline')):
                report = app.simdi_senkronla(folder)
            self.assertEqual(old, report['kaynakGuncellemeleri'])
            self.assertEqual(4, len(report['hatalar']))
            self.assertIn('old', app.json_oku(folder/'arsiv.json', {})['maclar'])

class NotificationEndpointTest(unittest.TestCase):
    def test_message_requires_configured_auth_and_does_not_change_archive(self):
        with patch.object(app, 'API_ANAHTARI', 'test-only'), patch.object(app, 'atomik_json_yaz') as writer:
            server = app.ThreadingHTTPServer(('127.0.0.1', 0), app.DudukIstekIsleyici)
            thread = threading.Thread(target=server.serve_forever, daemon=True)
            thread.start()
            try:
                url = f'http://127.0.0.1:{server.server_port}/v1/notification-test'
                with self.assertRaises(urllib.error.HTTPError) as failure:
                    urllib.request.urlopen(url)
                self.assertEqual(401, failure.exception.code)
                failure.exception.close()
                request = urllib.request.Request(url, headers={'Authorization':'Bearer test-only'})
                with urllib.request.urlopen(request) as response:
                    message = json.load(response)
                self.assertEqual('YENI_ATAMA', message['tur'])
                self.assertIn('test', message['baslik'])
                self.assertNotIn('anahtar', message)
                writer.assert_not_called()
            finally:
                server.shutdown()
                server.server_close()
                thread.join(timeout=2)

if __name__ == '__main__':
    unittest.main()
