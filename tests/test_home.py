import pathlib, unittest
P = pathlib.Path(__file__).resolve().parents[1] / 'src/app/pocket'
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
 def test_vigia_colors(self):
  src = (P/'MainActivity.java').read_text().lower()
  self.assertIn('0xff000000',src)
  self.assertIn('0xff3b82f6',src)
if __name__=='__main__': unittest.main()
