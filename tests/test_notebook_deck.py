import pathlib, unittest
P = pathlib.Path(__file__).resolve().parents[1] / 'src/app/pocket/NotebookDeck.java'
class NotebookDeck(unittest.TestCase):
 def test_keyboard_rows_are_not_split_by_a_pointing_stick(self):
  deck = P.read_text()
  keyboard = deck.split(' void drawKeyboard()',1)[1].split(' void switchLayer',1)[0]
  self.assertNotIn('trackPoint()', keyboard)
 def test_touchpad_keeps_all_three_clicks(self):
  deck = P.read_text()
  pad = deck.split(' void drawPad()',1)[1].split(' void pointer(',1)[0]
  for button in (1,2,4): self.assertIn(f'input.click({button})',pad)
if __name__=='__main__': unittest.main()
