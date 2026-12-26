"""Saves a screenshot when a UI test fails."""
from pathlib import Path

import pytest


@pytest.hookimpl(hookwrapper=True)
def pytest_runtest_makereport(item, call):
    outcome = yield
    report = outcome.get_result()
    browser = getattr(item, "funcargs", {}).get("driver")
    if report.when == "call" and report.failed and browser:
        folder = Path(__file__).parent / "screenshots"
        folder.mkdir(exist_ok=True)
        try:
            browser.save_screenshot(str(folder / f"{item.name}.png"))
        except Exception as error:  # an open alert can block screenshots
            print(f"Screenshot failed: {error}")
