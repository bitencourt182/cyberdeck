import pathlib, re, unittest, xml.etree.ElementTree as ET
P=pathlib.Path(__file__).resolve().parents[1]
S=P/'src/app/cyberdeck'
A='{http://schemas.android.com/apk/res/android}'
def body(src,start): return src.split(start,1)[1].split('\n void ',1)[0]
class StreamUi(unittest.TestCase):
 def setUp(self): self.main=(S/'MainActivity.java').read_text()
 def test_version_and_network_policy(self):
  m=ET.parse(P/'AndroidManifest.xml').getroot()
  self.assertEqual((m.get(A+'versionCode'),m.get(A+'versionName'),m.get('package')),('33','0.33','app.cyberdeck'))
  app=m.find('application')
  self.assertEqual(app.get(A+'usesCleartextTraffic'),'false'); self.assertEqual(app.get(A+'allowBackup'),'false')
 def test_favorite_offers_terminal_and_streaming_only(self):
  choose=body(self.main,' void choose(')
  self.assertIn('Terminal SSH',choose); self.assertIn('Desktop · Streaming (beta)',choose)
  self.assertNotRegex(self.main,r'VNC|RDP')
 def test_valid_pairing_skips_ssh(self):
  flow=body(self.main,' void streaming(')
  self.assertIn('streams.pin(f.host)',flow); self.assertNotIn('new Ssh',flow)
 def test_stream_closes_with_the_activity_and_in_background(self):
  self.assertIn('stream.close()',body(self.main,' void disconnect('))
  self.assertRegex(self.main,r'void onStop\(\)\{[^\n]*disconnect\(\)'); self.assertRegex(self.main,r'void onDestroy\(\)\{disconnect\(\)')
 def test_every_failure_kind_has_a_heading(self):
  kinds=re.search(r'enum Kind \{([A-Z,]+)\}',(S/'StreamException.java').read_text()).group(1).split(',')
  heading=body(self.main,' String heading(')
  for k in kinds: self.assertIn('case '+k+':',heading)
 def test_view_reuses_deck_and_square_viewport(self):
  v=(S/'StreamView.java').read_text()
  for used in ('new NotebookDeck(','DesktopViewport.height(','DesktopViewport.fit(','new SurfaceView('): self.assertIn(used,v)
 def test_rotation_never_recreates_the_activity(self):
  a=ET.parse(P/'AndroidManifest.xml').getroot().find('application/activity')
  self.assertLessEqual({'orientation','screenSize','smallestScreenSize','screenLayout'},set(a.get(A+'configChanges').split('|')))
 def test_decoder_asks_for_low_latency_h264(self):
  d=(S/'H264Decoder.java').read_text()
  for used in ('"video/avc"','"low-latency"','KEY_PRIORITY'): self.assertIn(used,d)
 def test_sound_is_played_and_never_ends_the_session(self):
  v=(S/'StreamView.java').read_text(); self.assertIn('speaker.release()',v); self.assertIn('STREAM_MUSIC',self.main)
  self.assertNotRegex((S/'Speaker.java').read_text(),r'StreamException|events\.')
 def test_new_name_keeps_the_stored_data_readable(self):
  app=ET.parse(P/'AndroidManifest.xml').getroot().find('application'); self.assertEqual(app.get(A+'label'),'Cyberdeck')
  box=(S/'SecretBox.java').read_text(); self.assertIn('"Cyberdeck:v1:SSH"',box); self.assertIn('"Cyberdeck:v1:STREAM:"',box)
 def test_client_key_is_wrapped_by_its_own_keystore_key(self):
  s=(S/'StreamStore.java').read_text()
  self.assertIn('"AndroidKeyStore"',s); self.assertIn('app.cyberdeck.streaming.aes.v1',s); self.assertIn('SecretBox.sealStreamKey',s)
  self.assertNotIn('app.cyberdeck.credentials.aes.v1',s)
 def test_no_permissive_tls_anywhere(self):
  for f in S.glob('*.java'): self.assertNotRegex(f.read_text(),r'HostnameVerifier|ALLOW_ALL|checkServerTrusted\([^)]*\)[^{]*\{\s*\}')
 def test_app_never_sends_text_events(self):
  self.assertIn('new StreamInput(new StreamNative())',(S/'StreamSession.java').read_text())
if __name__=='__main__':unittest.main()
