/**
 * SwiftRide - Seat Booking JS
 * Manages interactive seat selection layout, passenger detail fields, and booking submissions.
 */

let bookingData = {
    scheduleId: null,
    ticketPrice: 0,
    totalSeats: 0,
    bookedSeats: [],
    selectedSeats: []
};

document.addEventListener('DOMContentLoaded', () => {
    // Auth redirect check
    if (!auth.isLoggedIn()) {
        const currentUrl = encodeURIComponent(window.location.href);
        window.location.href = `/login.html?message=Please login to choose seats and book tickets&redirect=${currentUrl}`;
        return;
    }

    bookingData.scheduleId = getQueryParam('scheduleId');
    if (!bookingData.scheduleId) {
        window.location.href = '/index.html';
        return;
    }

    loadSeatLayout();

    // Confirm booking submission
    const bookingForm = document.getElementById('passenger-details-form');
    if (bookingForm) {
        bookingForm.addEventListener('submit', submitBooking);
    }
});

async function loadSeatLayout() {
    const layoutContainer = document.getElementById('seat-layout-grid');
    const detailsContainer = document.getElementById('bus-header-details');
    
    try {
        const data = await api.get(`/search/buses/${bookingData.scheduleId}`);
        const schedule = data.schedule;
        
        bookingData.ticketPrice = schedule.ticketPrice;
        bookingData.totalSeats = data.totalSeats;
        bookingData.bookedSeats = data.bookedSeats || [];

        // Render header details
        detailsContainer.innerHTML = `
            <div class="row">
                <div class="col-md-8">
                    <h4 class="mb-1">${schedule.bus.operatorName}</h4>
                    <p class="text-muted m-0">${schedule.bus.busType.replace('_', ' ')} | ${schedule.route.sourceCity} &rarr; ${schedule.route.destinationCity}</p>
                </div>
                <div class="col-md-4 text-md-end mt-3 mt-md-0">
                    <div class="h5 text-primary mb-0">Fare: ₹${schedule.ticketPrice} / seat</div>
                    <small class="text-muted">Travel Date: ${formatDateString(schedule.travelDate)}</small>
                </div>
            </div>
        `;

        renderGrid(layoutContainer);
    } catch (e) {
        showToast('Error loading seat layout: ' + e.message, 'error');
    }
}

function renderGrid(container) {
    container.innerHTML = '';
    
    // A standard seat grid has 4 seats per row with an aisle in the middle (Columns 1, 2, [Aisle], 3, 4)
    // Total rows = totalSeats / 4. Let's build rows dynamically.
    const totalSeats = bookingData.totalSeats;
    const colsPerRow = 4;
    const totalRows = Math.ceil(totalSeats / colsPerRow);
    
    let seatNumberCounter = 1;

    for (let r = 0; r < totalRows; r++) {
        // Left two seats
        for (let c = 1; c <= 2; c++) {
            if (seatNumberCounter <= totalSeats) {
                container.appendChild(createSeatElement(seatNumberCounter));
                seatNumberCounter++;
            }
        }
        
        // Aisle column separator
        const aisle = document.createElement('div');
        aisle.className = 'aisle-space';
        container.appendChild(aisle);

        // Right two seats
        for (let c = 3; c <= 4; c++) {
            if (seatNumberCounter <= totalSeats) {
                container.appendChild(createSeatElement(seatNumberCounter));
                seatNumberCounter++;
            }
        }
    }
}

function createSeatElement(seatNum) {
    const seatId = `Seat-${seatNum}`;
    const seat = document.createElement('div');
    seat.id = seatId;
    
    const isBooked = bookingData.bookedSeats.includes(String(seatNum));
    
    if (isBooked) {
        seat.className = 'seat booked';
        seat.innerText = seatNum;
    } else {
        seat.className = 'seat available';
        seat.innerText = seatNum;
        
        // Attach click listener for selection toggles
        seat.addEventListener('click', () => toggleSeatSelection(seat, seatNum));
    }
    
    return seat;
}

function toggleSeatSelection(seatElement, seatNum) {
    const index = bookingData.selectedSeats.indexOf(seatNum);
    
    if (index > -1) {
        // Seat already selected, deselect it
        bookingData.selectedSeats.splice(index, 1);
        seatElement.classList.remove('selected');
        seatElement.classList.add('available');
    } else {
        // Max 6 seats check
        if (bookingData.selectedSeats.length >= 6) {
            showToast('You can select a maximum of 6 seats per booking.', 'warning');
            return;
        }
        
        // Select seat
        bookingData.selectedSeats.push(seatNum);
        seatElement.classList.remove('available');
        seatElement.classList.add('selected');
    }
    
    updateBookingSummary();
}

function updateBookingSummary() {
    const summaryPanel = document.getElementById('booking-summary-panel');
    const passengerFormContainer = document.getElementById('passenger-forms-list');
    
    if (bookingData.selectedSeats.length === 0) {
        summaryPanel.innerHTML = `
            <div class="text-center py-4 text-muted">
                <i class="fas fa-couch fa-2x mb-2 d-block"></i>
                Please select at least one seat to continue.
            </div>
        `;
        document.getElementById('passenger-details-section').classList.add('d-none');
        return;
    }

    // Dynamic passenger detail forms rendering
    document.getElementById('passenger-details-section').classList.remove('d-none');
    
    // Sort selected seats numerically
    bookingData.selectedSeats.sort((a, b) => a - b);

    // Subtotal calculation
    const totalAmount = bookingData.selectedSeats.length * bookingData.ticketPrice;

    summaryPanel.innerHTML = `
        <div class="d-flex justify-content-between mb-2">
            <span>Seats Selected:</span>
            <strong class="text-primary">${bookingData.selectedSeats.join(', ')}</strong>
        </div>
        <div class="d-flex justify-content-between mb-3">
            <span>Ticket Fare (₹${bookingData.ticketPrice} x ${bookingData.selectedSeats.length}):</span>
            <strong>₹${totalAmount.toFixed(2)}</strong>
        </div>
        <hr>
        <div class="d-flex justify-content-between h5 text-dark">
            <span>Total Payable:</span>
            <strong class="text-primary">₹${totalAmount.toFixed(2)}</strong>
        </div>
    `;

    // Build passenger input fields
    passengerFormContainer.innerHTML = bookingData.selectedSeats.map((seatNum, idx) => {
        return `
            <div class="card p-3 mb-3 border">
                <h6 class="text-primary font-weight-bold mb-3"><i class="fas fa-user me-2"></i>Passenger for Seat ${seatNum}</h6>
                <div class="row">
                    <div class="col-md-5 mb-2">
                        <label class="form-label small text-muted">Full Name</label>
                        <input type="text" class="form-control form-control-sm pass-name" data-seat="${seatNum}" required placeholder="As in ID card">
                    </div>
                    <div class="col-md-3 mb-2">
                        <label class="form-label small text-muted">Age</label>
                        <input type="number" class="form-control form-control-sm pass-age" min="1" max="100" data-seat="${seatNum}" required placeholder="Age">
                    </div>
                    <div class="col-md-4 mb-2">
                        <label class="form-label small text-muted">Gender</label>
                        <select class="form-select form-select-sm pass-gender" data-seat="${seatNum}" required>
                            <option value="">Select</option>
                            <option value="Male">Male</option>
                            <option value="Female">Female</option>
                            <option value="Other">Other</option>
                        </select>
                    </div>
                </div>
            </div>
        `;
    }).join('');
}

let savedBookingPayload = null;

async function submitBooking(e) {
    e.preventDefault();
    
    // Collect passenger data
    const passengerNames = document.querySelectorAll('.pass-name');
    const passengerAges = document.querySelectorAll('.pass-age');
    const passengerGenders = document.querySelectorAll('.pass-gender');
    
    const passengers = [];
    for (let i = 0; i < passengerNames.length; i++) {
        const name = passengerNames[i].value.trim();
        const age = parseInt(passengerAges[i].value);
        const gender = passengerGenders[i].value;
        const seatNumber = passengerNames[i].getAttribute('data-seat');

        if (!name || !age || !gender || !seatNumber) {
            showToast('Please fill all passenger details correctly.', 'error');
            return;
        }

        passengers.push({
            name,
            age,
            gender,
            seatNumber
        });
    }

    savedBookingPayload = {
        scheduleId: parseInt(bookingData.scheduleId),
        passengers
    };

    openPaymentModal();
}

function openPaymentModal() {
    const modal = document.getElementById('paymentModal');
    if (!modal) return;

    const totalAmount = bookingData.selectedSeats.length * bookingData.ticketPrice;
    
    // Find route details
    const routeTextEl = document.getElementById('bus-header-details');
    const routeText = routeTextEl ? routeTextEl.querySelector('p').innerText : '';
    const routeName = routeText.includes('|') ? routeText.split('|')[1].trim() : 'SwiftRide Route';

    document.getElementById('pay-summary-route').innerText = routeName;
    document.getElementById('pay-summary-seats').innerText = bookingData.selectedSeats.join(', ');
    document.getElementById('pay-summary-amount').innerText = `₹${totalAmount.toFixed(2)}`;

    // Render QR Code using qrserver API
    const qrImg = document.getElementById('payment-qr-code-img');
    const upiData = encodeURIComponent(`upi://pay?pa=swiftride@upi&pn=SwiftRide%20Transit&am=${totalAmount.toFixed(2)}&cu=INR`);
    qrImg.src = `https://api.qrserver.com/v1/create-qr-code/?size=130x130&data=${upiData}`;

    selectPaymentMethod('qr');

    modal.classList.remove('d-none');
    setTimeout(() => modal.classList.add('show'), 50);
}

function closePaymentModal() {
    const modal = document.getElementById('paymentModal');
    if (!modal) return;
    modal.classList.remove('show');
    setTimeout(() => modal.classList.add('d-none'), 300);
    
    document.getElementById('paymentProgressOverlay').classList.add('d-none');
    document.getElementById('payment-loading-screen').classList.remove('d-none');
    document.getElementById('payment-success-screen').classList.add('d-none');
    resetProgressSteps();
}

function selectPaymentMethod(method) {
    document.querySelectorAll('.payment-method-btn').forEach(btn => btn.classList.remove('active'));
    document.getElementById(`pay-method-${method}`).classList.add('active');

    document.getElementById('payment-view-qr').classList.add('d-none');
    document.getElementById('payment-view-card').classList.add('d-none');
    document.getElementById('payment-view-net').classList.add('d-none');

    if (method === 'qr') {
        document.getElementById('payment-view-qr').classList.remove('d-none');
    } else if (method === 'card') {
        document.getElementById('payment-view-card').classList.remove('d-none');
    } else if (method === 'net') {
        document.getElementById('payment-view-net').classList.remove('d-none');
    }
}

function resetProgressSteps() {
    const steps = [1, 2, 3];
    steps.forEach(idx => {
        const el = document.getElementById(`step-${idx}`);
        if (idx === 1) {
            el.className = 'payment-step-item active';
            el.innerHTML = '<i class="fas fa-circle-notch fa-spin"></i> Initializing payment sandbox...';
        } else if (idx === 2) {
            el.className = 'payment-step-item';
            el.innerHTML = '<i class="far fa-circle"></i> Connecting with operator console...';
        } else if (idx === 3) {
            el.className = 'payment-step-item';
            el.innerHTML = '<i class="far fa-circle"></i> Authorizing funds routing...';
        }
    });
}

function delay(ms) {
    return new Promise(resolve => setTimeout(resolve, ms));
}

async function startDummyPayment() {
    if (!savedBookingPayload) return;

    const activeMethod = document.querySelector('.payment-method-btn.active').id;
    if (activeMethod === 'pay-method-card') {
        const cardNum = document.getElementById('pay-card-num').value.trim();
        const expiry = document.getElementById('pay-card-expiry').value.trim();
        const cvv = document.getElementById('pay-card-cvv').value.trim();
        if (!cardNum || !expiry || !cvv) {
            showToast('Please fill all card details.', 'warning');
            return;
        }
    } else if (activeMethod === 'pay-method-net') {
        const bank = document.getElementById('pay-bank-select').value;
        if (!bank) {
            showToast('Please select your bank.', 'warning');
            return;
        }
    }

    const progressOverlay = document.getElementById('paymentProgressOverlay');
    progressOverlay.classList.remove('d-none');

    try {
        await delay(900);
        const step1 = document.getElementById('step-1');
        step1.className = 'payment-step-item completed';
        step1.innerHTML = '<i class="fas fa-check-circle"></i> Payment sandbox initialized.';

        const step2 = document.getElementById('step-2');
        step2.className = 'payment-step-item active';
        step2.innerHTML = '<i class="fas fa-circle-notch fa-spin"></i> Connecting with operator console...';
        await delay(900);
        step2.className = 'payment-step-item completed';
        step2.innerHTML = '<i class="fas fa-check-circle"></i> Connected. Seats verified.';

        const step3 = document.getElementById('step-3');
        step3.className = 'payment-step-item active';
        step3.innerHTML = '<i class="fas fa-circle-notch fa-spin"></i> Authorizing funds routing...';
        await delay(900);
        step3.className = 'payment-step-item completed';
        step3.innerHTML = '<i class="fas fa-check-circle"></i> Funds authorized. Finalizing...';

        await delay(400);

        const result = await api.post('/booking/book', savedBookingPayload);
        
        document.getElementById('payment-loading-screen').classList.add('d-none');
        document.getElementById('payment-success-screen').classList.remove('d-none');

        // Add notification
        notifications.add(
            'Booking Successful!', 
            `Ticket booked on ${document.getElementById('pay-summary-route').innerText}. Ref: ${result.bookingReference}`
        );

        await delay(1500);
        closePaymentModal();
        window.location.href = `/booking-confirmation.html?bookingRef=${result.bookingReference}`;

    } catch (err) {
        showToast(err.message || 'Seat booking failed. Please try again.', 'error');
        closePaymentModal();
        loadSeatLayout();
    }
}

// Helper formatting
function formatDateString(dateStr) {
    if (!dateStr) return '';
    const date = new Date(dateStr);
    return date.toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' });
}
