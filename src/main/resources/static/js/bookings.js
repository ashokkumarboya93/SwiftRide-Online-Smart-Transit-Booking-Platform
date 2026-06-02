/**
 * SwiftRide - User Bookings history JS
 * Handles populating upcoming/completed/cancelled trips lists, triggers cancellations, and handles PDF downloads.
 */

document.addEventListener('DOMContentLoaded', () => {
    if (!auth.isLoggedIn()) {
        window.location.href = '/login.html';
        return;
    }

    const bookingsListContainer = document.getElementById('my-bookings-list');
    if (bookingsListContainer) {
        loadUserBookings();
    }

    // Confirmation details page
    const confContainer = document.getElementById('confirmation-details');
    if (confContainer) {
        loadConfirmationDetails();
    }
});

let userBookings = [];

async function loadUserBookings() {
    const listContainer = document.getElementById('my-bookings-list');
    listContainer.innerHTML = `
        <div class="text-center py-5">
            <div class="spinner-border text-primary" role="status">
                <span class="visually-hidden">Loading...</span>
            </div>
            <p class="mt-2 text-muted">Loading your bookings...</p>
        </div>
    `;

    try {
        const data = await api.get('/booking/my-bookings?page=0&size=50');
        userBookings = data.content || [];
        
        renderBookingsList('upcoming'); // Default tab

        // Bind tab clicks
        document.querySelectorAll('.bookings-tab').forEach(tab => {
            tab.addEventListener('click', function(e) {
                e.preventDefault();
                document.querySelectorAll('.bookings-tab').forEach(t => t.classList.remove('active'));
                this.classList.add('active');
                
                const filter = this.getAttribute('data-filter');
                renderBookingsList(filter);
            });
        });
    } catch (e) {
        listContainer.innerHTML = `
            <div class="alert alert-danger" role="alert">
                <i class="fas fa-exclamation-circle me-2"></i> Failed to load bookings: ${e.message}
            </div>
        `;
    }
}

function renderBookingsList(filter) {
    const listContainer = document.getElementById('my-bookings-list');
    const now = new Date();
    
    // Filter bookings depending on selected tab
    const filtered = userBookings.filter(booking => {
        const scheduleDate = new Date(booking.schedule.travelDate + 'T' + booking.schedule.departureTime);
        const isCancelled = booking.bookingStatus === 'CANCELLED';
        
        if (filter === 'cancelled') {
            return isCancelled;
        } else if (filter === 'completed') {
            return !isCancelled && scheduleDate < now;
        } else { // upcoming
            return !isCancelled && scheduleDate >= now;
        }
    });

    if (filtered.length === 0) {
        listContainer.innerHTML = `
            <div class="text-center py-5 bg-white rounded shadow-sm border">
                <i class="fas fa-ticket-alt fa-3x text-muted mb-3 d-block"></i>
                <h5>No ${filter} bookings found.</h5>
                <p class="text-muted">Plan your next trip now with SwiftRide!</p>
                <a href="/index.html" class="btn btn-custom mt-2">Book Bus Ticket</a>
            </div>
        `;
        return;
    }

    listContainer.innerHTML = filtered.map(booking => {
        const schedule = booking.schedule;
        const formattedDate = formatDateString(schedule.travelDate);
        
        let badgeClass = 'bg-success';
        if (booking.bookingStatus === 'CANCELLED') badgeClass = 'bg-danger';
        
        let actionButtons = `
            <button class="btn btn-sm btn-custom-outline me-2 mb-2 w-sm-100" onclick="downloadTicketPdf('${booking.bookingReference}')">
                <i class="fas fa-download me-1"></i> Ticket PDF
            </button>
        `;

        if (booking.cancellable) {
            actionButtons += `
                <button class="btn btn-sm btn-danger mb-2 w-sm-100" id="cancel-btn-${booking.bookingReference}" onclick="cancelBookingRef('${booking.bookingReference}')">
                    <i class="fas fa-times me-1"></i> Cancel Trip
                </button>
            `;
        }

        return `
            <div class="card shadow-sm border mb-4 rounded-3">
                <div class="card-header bg-white border-bottom py-3 d-flex justify-content-between align-items-center">
                    <div>
                        <span class="text-muted small">Reference: </span><strong>${booking.bookingReference}</strong>
                    </div>
                    <span class="badge ${badgeClass} px-3 py-2">${booking.bookingStatus}</span>
                </div>
                <div class="card-body p-4">
                    <div class="row align-items-center">
                        <div class="col-md-8">
                            <h5 class="font-weight-bold text-dark mb-1">${schedule.bus.operatorName}</h5>
                            <p class="text-muted small mb-3">${schedule.bus.busType.replace('_', ' ')} | Number: ${schedule.bus.busNumber}</p>
                            
                            <div class="row text-center text-md-start mb-3">
                                <div class="col-md-4">
                                    <div class="small text-muted">Departure</div>
                                    <div class="h6 font-weight-bold mb-0">${formatTime(schedule.departureTime)}</div>
                                    <div class="small text-dark">${schedule.route.sourceCity}</div>
                                </div>
                                <div class="col-md-3 text-center my-2 my-md-0 d-flex flex-column align-items-center justify-content-center">
                                    <div class="small text-muted">${schedule.route.duration}</div>
                                    <div style="height:2px; width:60px; background:#cbd5e1;"></div>
                                </div>
                                <div class="col-md-4">
                                    <div class="small text-muted">Arrival</div>
                                    <div class="h6 font-weight-bold mb-0">${formatTime(schedule.arrivalTime)}</div>
                                    <div class="small text-dark">${schedule.route.destinationCity}</div>
                                </div>
                            </div>

                            <div class="row small mt-3">
                                <div class="col-sm-6 mb-2">
                                    <span class="text-muted">Travel Date:</span> <strong class="text-dark">${formattedDate}</strong>
                                </div>
                                <div class="col-sm-6 mb-2">
                                    <span class="text-muted">Seat(s):</span> <strong class="text-primary">${booking.seatNumbers.join(', ')}</strong>
                                </div>
                            </div>
                        </div>
                        <div class="col-md-4 text-md-end border-start-md ps-md-4">
                            <div class="text-muted small">Paid Amount</div>
                            <div class="h4 text-primary font-weight-bold mb-3">₹${booking.totalAmount.toFixed(2)}</div>
                            <div class="d-flex flex-column">
                                ${actionButtons}
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        `;
    }).join('');
}

async function cancelBookingRef(bookingRef) {
    if (!confirm('Are you sure you want to cancel this trip booking? This will release your seats.')) {
        return;
    }

    const btn = document.getElementById(`cancel-btn-${bookingRef}`);
    btn.disabled = true;
    btn.innerHTML = `<i class="fas fa-spinner fa-spin me-1"></i> Cancelling...`;

    try {
        await api.post(`/booking/${bookingRef}/cancel`);
        showToast('Trip cancelled successfully. Seat released.', 'success');
        loadUserBookings(); // Refresh list
    } catch (e) {
        showToast('Cancellation failed: ' + e.message, 'error');
        btn.disabled = false;
        btn.innerHTML = `<i class="fas fa-times me-1"></i> Cancel Trip`;
    }
}

// Secure Tokenized PDF Download
async function downloadTicketPdf(bookingRef) {
    showToast('Preparing your PDF ticket...', 'info');
    
    try {
        const token = auth.getToken();
        
        // Fetch raw response arrayBuffer to send Bearer token securely
        const response = await fetch(`/api/booking/${bookingRef}/ticket`, {
            method: 'GET',
            headers: {
                'Authorization': `Bearer ${token}`
            }
        });

        if (!response.ok) {
            throw new Error('Could not download file. Credentials check failed.');
        }

        const blob = await response.blob();
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.style.display = 'none';
        a.href = url;
        a.download = `Ticket_${bookingRef}.pdf`;
        document.body.appendChild(a);
        a.click();
        window.URL.revokeObjectURL(url);
        showToast('Ticket PDF downloaded!', 'success');
    } catch (e) {
        showToast('Failed to download PDF ticket: ' + e.message, 'error');
    }
}

// Booking Confirmation success screen details
async function loadConfirmationDetails() {
    const bookingRef = getQueryParam('bookingRef');
    const container = document.getElementById('confirmation-details');
    
    if (!bookingRef) {
        window.location.href = '/index.html';
        return;
    }

    try {
        const booking = await api.get(`/booking/${bookingRef}`);
        const schedule = booking.schedule;

        // Log confirmation notification
        if (typeof notifications !== 'undefined') {
            notifications.add(
                'Booking Confirmed!',
                `Ref: ${booking.bookingReference} for travel from ${schedule.route.sourceCity} to ${schedule.route.destinationCity} is confirmed.`
            );
        }

        container.innerHTML = `
            <div class="text-center mb-4">
                <div class="display-1 text-success mb-2"><i class="far fa-check-circle"></i></div>
                <h3 class="font-weight-bold">Booking Confirmed!</h3>
                <p class="text-muted">A confirmation copy has been saved under reference: <strong class="text-dark">${booking.bookingReference}</strong></p>
            </div>

            <div class="card p-4 border rounded-3 mb-4">
                <h5 class="border-bottom pb-2 font-weight-bold mb-3"><i class="fas fa-receipt me-2"></i>Trip Summary</h5>
                
                <div class="row mb-2">
                    <div class="col-sm-5 text-muted">Operator:</div>
                    <div class="col-sm-7 font-weight-bold">${schedule.bus.operatorName}</div>
                </div>
                <div class="row mb-2">
                    <div class="col-sm-5 text-muted">Bus Number:</div>
                    <div class="col-sm-7 font-weight-bold">${schedule.bus.busNumber}</div>
                </div>
                <div class="row mb-2">
                    <div class="col-sm-5 text-muted">Route:</div>
                    <div class="col-sm-7 font-weight-bold">${schedule.route.sourceCity} &rarr; ${schedule.route.destinationCity}</div>
                </div>
                <div class="row mb-2">
                    <div class="col-sm-5 text-muted">Travel Date:</div>
                    <div class="col-sm-7 font-weight-bold">${formatDateString(schedule.travelDate)}</div>
                </div>
                <div class="row mb-2">
                    <div class="col-sm-5 text-muted">Departure Time:</div>
                    <div class="col-sm-7 font-weight-bold">${formatTime(schedule.departureTime)}</div>
                </div>
                <div class="row mb-2">
                    <div class="col-sm-5 text-muted">Seat(s):</div>
                    <div class="col-sm-7 font-weight-bold text-primary">${booking.seatNumbers.join(', ')}</div>
                </div>
                <div class="row mb-2">
                    <div class="col-sm-5 text-muted">Passenger(s):</div>
                    <div class="col-sm-7 font-weight-bold">${booking.passengers.map(p => p.name).join(', ')}</div>
                </div>
                <hr>
                <div class="row h5 text-dark">
                    <div class="col-sm-5">Amount Paid:</div>
                    <div class="col-sm-7 font-weight-bold text-success">₹${booking.totalAmount.toFixed(2)}</div>
                </div>
            </div>

            <div class="d-flex gap-3 justify-content-center">
                <button class="btn btn-custom px-4" onclick="downloadTicketPdf('${booking.bookingReference}')">
                    <i class="fas fa-file-download me-2"></i>Download PDF Ticket
                </button>
                <a href="/my-bookings.html" class="btn btn-custom-outline px-4">
                    <i class="fas fa-history me-2"></i>View History
                </a>
            </div>
        `;
    } catch (e) {
        container.innerHTML = `
            <div class="alert alert-danger" role="alert">
                <i class="fas fa-exclamation-circle me-2"></i> Failed to retrieve confirmation info: ${e.message}
            </div>
        `;
    }
}

// Helpers
function formatTime(timeStr) {
    if (!timeStr) return '';
    const parts = timeStr.split(':');
    let hours = parseInt(parts[0]);
    const minutes = parts[1];
    const ampm = hours >= 12 ? 'PM' : 'AM';
    hours = hours % 12;
    hours = hours ? hours : 12;
    return `${hours}:${minutes} ${ampm}`;
}

function formatDateString(dateStr) {
    if (!dateStr) return '';
    const date = new Date(dateStr);
    return date.toLocaleDateString('en-IN', { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' });
}
