"""Exercise the dashboard in Chromium with an isolated synthetic dataset."""
from pathlib import Path
from shutil import which
from playwright.sync_api import sync_playwright

with sync_playwright() as runtime:
    browser=runtime.chromium.launch(executable_path=which("google-chrome"),args=["--no-sandbox"])
    page=browser.new_page()
    errors=[]
    page.on("pageerror",lambda error: errors.append(str(error)))
    page.route("**/auth/v1/token?*",lambda r:r.fulfill(json={"access_token":"qa"}))
    assets=[dict(id=str(i),nomor="G-"+str(i),unit="QA",status="OPERATING",penyulang="QA",alamat="Test") for i in range(25)]
    page.route("**/rest/v1/gardu?*",lambda r:r.fulfill(json=assets))
    page.route("**/rest/v1/pengukuran?*",lambda r:r.fulfill(json=[dict(id="m",gardu_id="1",waktu="2025-06-01T12:00:00Z",periode="WBP",beban=55,timpang=12,v0=55,v1=56,v2=62,v3=220,v4=221,v5=222)]))
    page.goto("http://localhost:8020")
    page.fill("#email","qa");page.fill("#pw","fixture");page.click("#enter")
    assert page.locator("#kpis .num").first.inner_text()=="25"
    page.click("[data-tab=registry]");page.click("#next")
    assert "2 / 2" in page.locator("#paging").inner_text()
    page.fill("#find","G-1");page.get_by_role("button",name="G-1",exact=True).click()
    assert "55%" in page.locator("#hist").inner_text()
    page.select_option("#statusFilter","none")
    assert not page.locator("#listResults").get_by_text("G-1",exact=True).count()
    page.set_viewport_size({"width":380,"height":800});page.click("[data-tab=overview]")
    assert page.locator("#coverage").is_visible()
    assert not errors, errors
    browser.close()
