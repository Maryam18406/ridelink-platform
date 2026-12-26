const tripSelect = document.getElementById('trip');
const summary = document.getElementById('summary');
const chat = document.getElementById('chat');
const question = document.getElementById('question');
const sendButton = document.getElementById('sendButton');
const clearButton = document.getElementById('clearButton');
const GREETING = 'Hello! Ask me about RideLink, or give me a trip number.';

let conversation = []; // what we send to the AI, oldest first

// ---------- Trip summary ----------

async function loadTrips() {
    const trips = (await api('/api/trips')).filter(trip => trip.tripStatus === 'Completed');
    tripSelect.innerHTML = trips.map(trip => `<option value="${trip.tripId}">#${trip.tripId} ${
        escapeHtml(trip.pickupLocation)} to ${escapeHtml(trip.destination)}</option>`).join('')
        || '<option value="">No completed trips</option>';
}

document.getElementById('summaryForm').addEventListener('submit', async event => {
    event.preventDefault();
    if (!tripSelect.value) return;

    const button = document.getElementById('summaryButton');
    button.disabled = true;
    tripSelect.disabled = true;
    summary.classList.remove('text-danger');
    summary.textContent = 'Writing...';
    try {
        summary.textContent = (await api(`/api/ai/trips/${tripSelect.value}/summary`, 'POST')).text;
    } catch (error) {
        summary.classList.add('text-danger');
        summary.textContent = error.message;
    } finally {
        button.disabled = false;
        tripSelect.disabled = false;
    }
});

tripSelect.addEventListener('change', () => { summary.textContent = ''; });

// ---------- Support chat ----------

function addBubble(type, text) {
    const bubble = document.createElement('div');
    bubble.className = `bubble ${type}`;
    bubble.dir = 'auto'; // shows Arabic from right to left
    bubble.textContent = text;
    chat.append(bubble);
    chat.scrollTop = chat.scrollHeight;
    return bubble;
}

function startChat() {
    conversation = [];
    chat.replaceChildren();
    addBubble('assistant', GREETING);
    question.focus();
}

document.getElementById('chatForm').addEventListener('submit', async event => {
    event.preventDefault();
    const text = question.value.trim();
    if (!text || sendButton.disabled) return;

    question.value = '';
    sendButton.disabled = true;
    clearButton.disabled = true;
    const userBubble = addBubble('user', text);
    const waiting = addBubble('assistant', 'Typing...');
    conversation.push({ role: 'user', content: text });

    try {
        const reply = (await api('/api/ai/chat', 'POST', { messages: conversation.slice(-10) })).text;
        conversation.push({ role: 'assistant', content: reply });
        waiting.remove();
        addBubble('assistant', reply);
    } catch (error) {
        // Puts the message back so it can be sent again.
        conversation.pop();
        waiting.remove();
        userBubble.remove();
        addBubble('error', error.message);
        question.value = text;
    } finally {
        sendButton.disabled = false;
        clearButton.disabled = false;
        question.focus();
    }
});

clearButton.addEventListener('click', startChat);

// ---------- Start ----------

async function start() {
    startChat();
    try {
        await loadTrips();
        const { configured } = await api('/api/ai/status');
        if (!configured) {
            showMessage('message', 'The AI is not set up yet. Add an API key and restart RideLink.', 'warning');
        }
    } catch (error) {
        tripSelect.innerHTML = '<option value="">Trips could not be loaded</option>';
        showMessage('message', error.message, 'danger');
    }
}

start();
