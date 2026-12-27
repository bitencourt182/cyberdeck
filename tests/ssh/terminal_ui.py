"""Runs real bundled xterm in Chromium; native bridge is substituted (not an Android device test)."""
import os, pathlib
from playwright.sync_api import sync_playwright
ASSETS = pathlib.Path(__file__).resolve().parents[2]/'assets/terminal'
assert (ASSETS/'index.html').exists(), 'missing bundled interactive terminal'
with sync_playwright() as pw:
    browser = pw.chromium.launch(executable_path=os.environ.get('CHROME_PATH'),args=['--no-sandbox'])
    page = browser.new_page(viewport={'width':640,'height':480})
    errors=[]; page.on('pageerror',lambda e:errors.append(str(e)))
    page.add_init_script("""window.received=[];window.sizes=[]; let first=true;
    window.Cyberdeck={ready:(c,r)=>sizes.push([c,r]), resize:(c,r)=>sizes.push([c,r]),
    send:s=>{received.push(s);return true},read:()=>{if (!first) return '';first=false;
    return btoa('\\x1b[31mSAFE <b>text</b>\\x1b[0m')}};""")
    page.route('https://cyberdeck.invalid/**',lambda route:route.fulfill(path=ASSETS/route.request.url.rsplit('/',1)[-1]))
    page.goto('https://cyberdeck.invalid/index.html')
    page.wait_for_function('() => window.sizes.length && document.querySelector(".xterm-rows").innerText.includes("<b>text</b>")')
    assert page.get_by_role('button',name='Ctrl-C',exact=True).evaluate('el => { const s = getComputedStyle(el); return [s.backgroundColor,s.color,s.clipPath.startsWith("polygon")] }') == ['rgb(59, 130, 246)','rgb(169, 200, 255)',True]
    initial=page.evaluate('sizes.at(-1)'); page.set_viewport_size({'width':400,'height':340})
    page.wait_for_function('cols => sizes.at(-1)[0] < cols', arg=initial[0])
    page.get_by_role('button',name='Ctrl-C',exact=True).click(); page.get_by_role('button',name='Tab',exact=True).click()
    page.locator('.xterm-helper-textarea').focus(); page.keyboard.type('id'); page.keyboard.press('Enter')
    assert ''.join(page.evaluate('received'))=='\x03\tid\r'; assert not errors,errors
    browser.close();print('PASS: real xterm renders escape sequences and literal markup, resizes, accepts key bar and keyboard input')
