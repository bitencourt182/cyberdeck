import pathlib, unittest
P = pathlib.Path(__file__).resolve().parents[1] / 'src/app/cyberdeck/NotebookDeck.java'
class NotebookDeck(unittest.TestCase):
 def test_keyboard_rows_are_not_split_by_a_pointing_stick(self):
  deck = P.read_text()
  keyboard = deck.split(' void drawKeyboard()',1)[1].split(' void switchLayer',1)[0]
  self.assertNotIn('trackPoint()', keyboard)
 def test_touchpad_keeps_all_three_clicks(self):
  deck = P.read_text()
  pad = deck.split(' void drawPad()',1)[1].split(' void pointer(',1)[0]
  for button in (1,2,4): self.assertIn(f'input.click({button})',pad if button!=2 else deck)
  self.assertIn('Wheel wheel=wheel();',pad); self.assertIn('scroller(w);return w;',deck); self.assertIn('input.scroll(clicks)',deck)
 def test_keyboard_and_touchpad_share_the_screen_without_a_keypad(self):
  deck = P.read_text()
  self.assertNotIn('Mudar para', deck); self.assertNotIn('drawNumpad', deck)
  self.assertIn('drawKeyboard();drawPad();', deck)
if __name__=='__main__': unittest.main()
