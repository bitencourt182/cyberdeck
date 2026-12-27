import pathlib, unittest
P = pathlib.Path(__file__).resolve().parents[1] / 'src/app/cyberdeck'
class Home(unittest.TestCase):
 def test_initial_screen_lists_favorites_without_config_form(self):
  src = (P/'MainActivity.java').read_text()
  home = src.split('void home()',1)[1].split('\n void ',1)[0]
  self.assertIn('listFavorites()', home)
  self.assertIn('Nova conexão', home)
  self.assertNotIn('field(',home)
 def test_setup_does_not_request_fingerprint(self):
  src = (P/'MainActivity.java').read_text()
  setup = src.split(' void form(',1)[1].split(' void choose(',1)[0]
  self.assertNotIn('key=field',setup)
 def test_every_theme_has_matching_native_styles(self):
  import re, xml.etree.ElementTree as ET
  found=re.findall(r'new Skin\("(\w+)","[^"]*","[^"]*",0xff(\w{6}),0xff(\w{6})',(P/'Skin.java').read_text())
  self.assertGreaterEqual(len(found),6)
  root=ET.parse(P.parents[2]/'res/values/theme.xml').getroot()
  for i,accent,light in found:
   for kind in ('Skin','SkinDialog'):
    style=root.find(f"style[@name='{kind}_{i}']")
    self.assertEqual(style.findtext("item[@name='android:colorAccent']"),'#'+accent)
    self.assertEqual(style.findtext("item[@name='android:textColorLink']"),'#'+light)
if __name__=='__main__': unittest.main()
