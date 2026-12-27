import unittest, pathlib, xml.etree.ElementTree as ET
P=pathlib.Path(__file__).resolve().parents[1]
class Package(unittest.TestCase):
 def test_minimal_permissions_and_no_backup(self):
  f=P/'AndroidManifest.xml'; self.assertTrue(f.exists(),'manifest missing'); m=ET.parse(f); a='{http://schemas.android.com/apk/res/android}'; self.assertEqual([p.get(a+'name') for p in m.findall('uses-permission')],['android.permission.INTERNET']); self.assertEqual(m.find('application').get(a+'allowBackup'),'false'); self.assertTrue((P/'src/app/cyberdeck/MainActivity.java').exists())
if __name__=='__main__':unittest.main()
