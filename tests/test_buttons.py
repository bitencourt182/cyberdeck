import pathlib, unittest, xml.etree.ElementTree as ET
P=pathlib.Path(__file__).resolve().parents[1]
class Buttons(unittest.TestCase):
 def test_native_buttons_share_one_background(self):
  root=ET.parse(P/'res/values/theme.xml').getroot()
  theme=root.find("style[@name='PocketTheme']")
  for attr in ('buttonStyle','buttonBarButtonStyle','buttonBarPositiveButtonStyle','buttonBarNegativeButtonStyle','buttonBarNeutralButtonStyle'):
   self.assertEqual(theme.findtext(f"item[@name='android:{attr}']"),'@style/PocketButton')
  style=root.find("style[@name='PocketButton']")
  self.assertEqual(style.findtext("item[@name='android:background']"),'@drawable/pocket_button')
  self.assertEqual(style.findtext("item[@name='android:textColor']"),'?android:attr/textColorLink')
  self.assertIn('app.pocket.Plate',(P/'res/drawable/pocket_button.xml').read_text())
 def test_favorites_and_landing_action_inherit_common_style(self):
  src=(P/'src/app/pocket/MainActivity.java').read_text()
  self.assertNotIn('add.setBackground',src)
  self.assertNotIn('item.setBackground',src)
 def test_terminal_button_has_brand_colors_and_cut_corners(self):
  css=(P/'assets/terminal/terminal.css').read_text()
  button=css.split('}button{')[1].split('}')[0].lower()
  for value in ('color:var(--light,#a9c8ff)','background:var(--accent,#3b82f6)','clip-path'):self.assertIn(value,button)
if __name__=='__main__':unittest.main()
