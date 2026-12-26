import pathlib, unittest, xml.etree.ElementTree as ET
P=pathlib.Path(__file__).resolve().parents[1]
A='{http://schemas.android.com/apk/res/android}'
class Icon(unittest.TestCase):
 def test_launcher_has_adaptive_cyberdeck_icon(self):
  app=ET.parse(P/'AndroidManifest.xml').find('application')
  self.assertEqual(app.get(A+'icon'),'@mipmap/ic_launcher')
  self.assertEqual(app.get(A+'roundIcon'),'@mipmap/ic_launcher')
  resource=ET.parse(P/'res/mipmap-anydpi-v26/ic_launcher.xml').getroot()
  self.assertEqual(resource.tag,'adaptive-icon')
  fg=resource.find('foreground').get(A+'drawable').split('/')[-1]
  back=resource.find('background').get(A+'drawable').split('/')[-1]
  self.assertIn('M0,0H108V108H0Z',(P/f'res/drawable/{back}.xml').read_text()) # the field reaches every edge
  art=ET.parse(P/f'res/drawable/{fg}.xml').getroot()
  self.assertEqual(len(art.findall('path')),2) # white letters, red cursor
if __name__=='__main__':unittest.main()
