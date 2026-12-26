// Each number loads separately, so one failure does not blank the whole page.
async function loadStat(id, path, format = String) {
    const element = document.getElementById(id);
    try {
        element.textContent = format(await api(path));
    } catch (error) {
        element.textContent = 'N/A';
        showMessage('message', error.message, 'danger');
    }
}

async function loadLatestTrips() {
    const body = document.getElementById('latestTrips');
    try {
        const trips = await api('/api/trips');
        const latest = trips
            .sort((a, b) => b.tripDate.localeCompare(a.tripDate))
            .slice(0, 5);

        body.innerHTML = latest.map(trip => `
            <tr>
                <td>${escapeHtml(formatDate(trip.tripDate))}</td>
                <td>${escapeHtml(fullName(trip.rider))}</td>
                <td>${escapeHtml(fullName(trip.driver))}</td>
                <td>${escapeHtml(trip.pickupLocation)} to ${escapeHtml(trip.destination)}</td>
                <td>${escapeHtml(trip.tripType)}</td>
                <td class="text-end">${formatMoney(trip.fare)}</td>
                <td>${escapeHtml(trip.tripStatus)}</td>
            </tr>`).join('') || '<tr><td colspan="7">No trips yet.</td></tr>';
    } catch (error) {
        body.innerHTML = '<tr><td colspan="7">Trips could not be loaded.</td></tr>';
        showMessage('message', error.message, 'danger');
    }
}

loadStat('riders', '/api/riders/count');
loadStat('drivers', '/api/drivers/count');
loadStat('vehicles', '/api/vehicles/count');
loadStat('trips', '/api/trips/count');
loadStat('revenue', '/api/payments/revenue', formatMoney);
loadStat('rating', '/api/ratings/average', value => `${Number(value ?? 0).toFixed(1)} / 5`);
loadLatestTrips();
