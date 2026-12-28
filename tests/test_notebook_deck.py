import pathlib, unittest
P = pathlib.Path(__file__).resolve().parents[1] / 'src/app/cyberdeck/NotebookDeck.java'
class NotebookDeck(unittest.TestCase):
 def test_keyboard_rows_are_not_split_by_a_pointing_stick(self):
  deck = P.read_text()
  keyboard = deck.split(' void drawKeyboard()',1)[1].split(' void switchLayer',1)[0]
  self.assertNotIn('trackPoint()', keyboard)
 def test_the_screen_is_the_only_touchpad(self):
  deck = P.read_text(); view = P.with_name('StreamView.java').read_text(); pad = P.with_name('ScreenPad.java').read_text()
  for gone in ('Wheel','drawPad','input.click','input.scroll','input.move','drawNumpad','Mudar para'): self.assertNotIn(gone, deck)
  self.assertIn('new ScreenPad(viewport,deck.input)', view)
  for used in ('input.move(','input.click(1)','input.click(4)','input.scroll(clicks)'): self.assertIn(used, pad)
if __name__=='__main__': unittest.main()
