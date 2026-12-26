"""Selenium tests for the RideLink pages.

RideLink must be running. Every test removes the records it creates.
Run:  python -m pytest testing/ui -v
"""
import json
import os
import time
import urllib.error
import urllib.request

import pytest
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.support import expected_conditions as ec
from selenium.webdriver.support.ui import Select, WebDriverWait

BASE = os.environ.get("RIDELINK_URL", "http://localhost:8090")
PAGES = {
    "riders": "Riders", "drivers": "Drivers", "vehicles": "Vehicles",
    "trips": "Trips", "payments": "Payments", "ratings": "Ratings",
}


def api(path, method="GET", body=None):
    request = urllib.request.Request(
        BASE + path, method=method,
        data=json.dumps(body).encode() if body else None,
        headers={"Content-Type": "application/json"},
    )
    with urllib.request.urlopen(request, timeout=10) as response:
        text = response.read().decode()
        return json.loads(text) if text else None


@pytest.fixture(scope="session")
def driver():
    options = webdriver.ChromeOptions()
    options.add_argument("--window-size=1400,1000")
    if os.environ.get("SHOW_BROWSER") != "1":
        options.add_argument("--headless=new")
    if os.environ.get("CI"):
        options.add_argument("--no-sandbox")
        options.add_argument("--disable-dev-shm-usage")
    browser = webdriver.Chrome(options=options)
    yield browser
    browser.quit()


@pytest.fixture
def unique():
    """A number that makes phone numbers and emails different on every run."""
    return str(time.time_ns())[-9:]


@pytest.fixture
def new_rider(unique):
    rider = api("/api/riders", "POST", {
        "firstName": "Selenium", "lastName": unique,
        "phoneNo": "01" + unique, "email": f"rider{unique}@example.com",
    })
    yield rider
    try:
        api(f"/api/riders/{rider['riderId']}", "DELETE")
    except urllib.error.HTTPError as error:
        if error.code != 404:  # 404 means the test already deleted it
            raise


def wait(driver):
    return WebDriverWait(driver, 10)


def open_page(driver, name):
    driver.get(f"{BASE}/{name}")
    wait(driver).until(lambda d: "Loading" not in d.find_element(By.ID, "rows").text)


def open_form(driver, button):
    button.click()
    wait(driver).until(ec.visibility_of_element_located((By.ID, "saveButton")))
    time.sleep(0.4)  # lets the opening animation finish


def fill(driver, **values):
    for name, value in values.items():
        field = driver.find_element(By.ID, name)
        field.clear()
        field.send_keys(value)


def save(driver):
    driver.find_element(By.ID, "saveButton").click()


def wait_for_message(driver, text):
    wait(driver).until(ec.text_to_be_present_in_element((By.ID, "message"), text))


def search(driver, text):
    box = driver.find_element(By.ID, "search")
    box.clear()
    box.send_keys(text)
    return driver.find_elements(By.CSS_SELECTOR, "#rows tr")


def test_dashboard_matches_the_api(driver):
    driver.get(BASE)
    for name in ("riders", "drivers", "vehicles", "trips"):
        expected = str(api(f"/api/{name}/count"))
        wait(driver).until(ec.text_to_be_present_in_element((By.ID, name), expected))
        assert driver.find_element(By.ID, name).text == expected


@pytest.mark.parametrize("name,title", PAGES.items())
def test_management_page_lists_every_record(driver, name, title):
    open_page(driver, name)
    assert driver.find_element(By.TAG_NAME, "h1").text == title
    edit_buttons = driver.find_elements(By.CSS_SELECTOR, "[data-action='edit']")
    assert len(edit_buttons) == api(f"/api/{name}/count")


def test_add_edit_and_delete_rider(driver, unique):
    open_page(driver, "riders")
    open_form(driver, driver.find_element(By.ID, "addButton"))
    fill(driver, firstName="Selenium", lastName=unique,
         phoneNo="01" + unique, email=f"ui{unique}@example.com")
    save(driver)
    wait_for_message(driver, "was added")
    rider_id = next(r["riderId"] for r in api("/api/riders") if r["lastName"] == unique)

    try:
        rows = search(driver, unique)
        assert len(rows) == 1
        open_form(driver, rows[0].find_element(By.CSS_SELECTOR, "[data-action='edit']"))
        fill(driver, firstName="Changed")
        save(driver)
        wait_for_message(driver, "was updated")
        assert api(f"/api/riders/{rider_id}")["firstName"] == "Changed"

        search(driver, unique)[0].find_element(By.CSS_SELECTOR, "[data-action='delete']").click()
        wait(driver).until(ec.alert_is_present()).accept()
        wait_for_message(driver, "was deleted")
    finally:
        remaining = [r for r in api("/api/riders") if r["riderId"] == rider_id]
        if remaining:
            api(f"/api/riders/{rider_id}", "DELETE")
    assert not remaining


def test_invalid_phone_number_is_refused(driver, unique):
    before = api("/api/riders/count")
    open_page(driver, "riders")
    open_form(driver, driver.find_element(By.ID, "addButton"))
    fill(driver, firstName="Selenium", lastName=unique, phoneNo="abc", email=f"x{unique}@example.com")
    save(driver)
    error = driver.find_element(By.CSS_SELECTOR, "#phoneNo + .invalid-feedback")
    assert "digits" in error.text
    assert api("/api/riders/count") == before


def test_duplicate_email_is_refused(driver, unique, new_rider):
    before = api("/api/riders/count")
    open_page(driver, "riders")
    open_form(driver, driver.find_element(By.ID, "addButton"))
    fill(driver, firstName="Copy", lastName="Rider",
         phoneNo="02" + unique, email=new_rider["email"])
    save(driver)
    wait(driver).until(ec.text_to_be_present_in_element((By.ID, "formMessage"), "already uses"))
    assert api("/api/riders/count") == before


def test_rider_with_trips_cannot_be_deleted(driver):
    rider_id = api("/api/trips")[0]["rider"]["riderId"]
    open_page(driver, "riders")
    driver.find_element(By.CSS_SELECTOR, f"[data-action='delete'][data-id='{rider_id}']").click()
    wait(driver).until(ec.alert_is_present()).accept()
    wait_for_message(driver, "has trips on record")
    assert api(f"/api/riders/{rider_id}")


def test_html_in_a_name_is_shown_as_text(driver, new_rider, unique):
    changed = {**new_rider, "firstName": "<b id='injected'>Bold</b>"}
    api(f"/api/riders/{new_rider['riderId']}", "PUT", changed)
    open_page(driver, "riders")
    assert "<b id=" in search(driver, unique)[0].text
    assert not driver.find_elements(By.ID, "injected")


def test_payment_form_copies_the_fare(driver, new_rider):
    trip = api("/api/trips", "POST", {
        "rider": {"riderId": new_rider["riderId"]}, "driver": None,
        "pickupLocation": "Test A", "destination": "Test B",
        "tripDate": "2026-12-26T10:00:00", "tripType": "Ride",
        "fare": 77.5, "tripStatus": "Completed",
    })
    try:
        open_page(driver, "payments")
        open_form(driver, driver.find_element(By.ID, "addButton"))
        Select(driver.find_element(By.ID, "trip")).select_by_value(str(trip["tripId"]))
        assert float(driver.find_element(By.ID, "amount").get_attribute("value")) == 77.5
    finally:
        api(f"/api/trips/{trip['tripId']}", "DELETE")


def test_ai_assistant_page_opens(driver):
    # Does not call the AI, so it needs no key and uses no free requests.
    driver.get(f"{BASE}/assistant")
    wait(driver).until(ec.text_to_be_present_in_element((By.ID, "chat"), "Hello!"))
    completed = [t for t in api("/api/trips") if t["tripStatus"] == "Completed"]
    wait(driver).until(lambda d: len(d.find_elements(By.CSS_SELECTOR, "#trip option")) == len(completed))
