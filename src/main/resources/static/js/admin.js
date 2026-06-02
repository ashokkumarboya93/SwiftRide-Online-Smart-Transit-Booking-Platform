/**
 * SwiftRide - Admin Core JS
 * Handles Admin Authorization redirects, Sidebar navigation links, Dashboards stats,
 * Chart.js rendering, and CRUD operations for Buses, Routes, Schedules, and Bookings.
 */

document.addEventListener('DOMContentLoaded', () => {
    // Role Authorization Block
    if (!auth.isLoggedIn() || !auth.isAdmin()) {
        window.location.href = '/login.html?message=Access restricted. Administrators only.';
        return;
    }

    // Set Admin FullName in sidebar header if element exists
    const adminNameEl = document.getElementById('admin-sidebar-name');
    if (adminNameEl) {
        adminNameEl.innerText = auth.getUser().fullName;
    }

    // Identify which admin screen is active
    const pageId = document.body.getAttribute('data-admin-page');
    if (pageId) {
        initializeAdminPage(pageId);
    }
});

function initializeAdminPage(page) {
    switch (page) {
        case 'dashboard':
            loadDashboardData();
            break;
        case 'buses':
            setupBusesCRUD();
            break;
        case 'routes':
            setupRoutesCRUD();
            break;
        case 'schedules':
            setupSchedulesCRUD();
            break;
        case 'bookings':
            setupBookingsAdmin();
            break;
        case 'logs':
            loadAuditLogs(0);
            break;
    }
}

// ----------------- 1. DASHBOARD & CHART.JS -----------------
async function loadDashboardData() {
    try {
        const stats = await api.get('/admin/dashboard');

        // Render Cards metrics
        document.getElementById('total-bookings-count').innerText = stats.totalBookings;
        document.getElementById('total-revenue-count').innerText = '₹' + stats.totalRevenue.toLocaleString('en-IN');
        document.getElementById('total-routes-count').innerText = stats.totalRoutes;
        document.getElementById('total-buses-count').innerText = stats.totalBuses;

        // Render Bookings Trend Chart (Line)
        const trendCtx = document.getElementById('bookingsTrendChart').getContext('2d');
        new Chart(trendCtx, {
            type: 'line',
            data: {
                labels: stats.bookingsTrend.map(t => t.month),
                datasets: [{
                    label: 'Bookings Count',
                    data: stats.bookingsTrend.map(t => t.count),
                    borderColor: '#4361ee',
                    backgroundColor: 'rgba(67, 97, 238, 0.1)',
                    tension: 0.4,
                    fill: true
                }]
            },
            options: { responsive: true, plugins: { legend: { display: false } } }
        });

        // Render Route Popularity Chart (Bar)
        const routeCtx = document.getElementById('routePopularityChart').getContext('2d');
        new Chart(routeCtx, {
            type: 'bar',
            data: {
                labels: stats.routePopularity.map(r => r.route.substring(0, 15)),
                datasets: [{
                    label: 'Tickets Booked',
                    data: stats.routePopularity.map(r => r.count),
                    backgroundColor: ['#4361ee', '#4cc9f0', '#3a0ca3', '#7209b7', '#f72585']
                }]
            },
            options: { responsive: true, plugins: { legend: { display: false } } }
        });

        // Render Revenue Trend Chart (Doughnut)
        const revCtx = document.getElementById('revenueChart').getContext('2d');
        new Chart(revCtx, {
            type: 'doughnut',
            data: {
                labels: stats.revenueTrend.map(r => r.month),
                datasets: [{
                    data: stats.revenueTrend.map(r => r.revenue),
                    backgroundColor: ['#10b981', '#3b82f6', '#f59e0b', '#ef4444', '#8b5cf6']
                }]
            },
            options: { responsive: true }
        });

        // Load recent bookings list
        loadRecentBookings();
    } catch (e) {
        showToast('Dashboard stats failed to load: ' + e.message, 'error');
    }
}

async function loadRecentBookings() {
    const tableBody = document.getElementById('recent-bookings-tbody');
    try {
        const bookingsPage = await api.get('/admin/bookings?page=0&size=5');
        const list = bookingsPage.content || [];
        
        if (list.length === 0) {
            tableBody.innerHTML = `<tr><td colspan="6" class="text-center">No bookings found.</td></tr>`;
            return;
        }

        tableBody.innerHTML = list.map(b => `
            <tr>
                <td><strong>${b.bookingReference}</strong></td>
                <td>${b.user.fullName}</td>
                <td>${b.schedule.bus.operatorName}</td>
                <td>${b.schedule.route.sourceCity} &rarr; ${b.schedule.route.destinationCity}</td>
                <td>₹${b.totalAmount}</td>
                <td><span class="badge ${b.bookingStatus === 'CANCELLED' ? 'bg-danger' : 'bg-success'}">${b.bookingStatus}</span></td>
            </tr>
        `).join('');
    } catch (e) {
        tableBody.innerHTML = `<tr><td colspan="6" class="text-center text-danger">Failed to load bookings.</td></tr>`;
    }
}

// ----------------- 2. BUSES CRUD -----------------
let busesCurrentPage = 0;
let busesSearchQuery = '';

function setupBusesCRUD() {
    loadBusesList(0);

    const searchInput = document.getElementById('bus-search-input');
    if (searchInput) {
        searchInput.addEventListener('input', debounce(e => {
            busesSearchQuery = e.target.value;
            loadBusesList(0);
        }, 500));
    }

    const busForm = document.getElementById('bus-form');
    if (busForm) {
        busForm.addEventListener('submit', saveBusForm);
    }
}

async function loadBusesList(page) {
    busesCurrentPage = page;
    const tbody = document.getElementById('buses-tbody');
    tbody.innerHTML = `<tr><td colspan="7" class="text-center"><i class="fas fa-spinner fa-spin me-2"></i> Loading buses...</td></tr>`;

    try {
        const queryParams = `?page=${page}&size=10&query=${encodeURIComponent(busesSearchQuery)}`;
        const pageData = await api.get(`/admin/buses${queryParams}`);
        const list = pageData.content || [];

        if (list.length === 0) {
            tbody.innerHTML = `<tr><td colspan="7" class="text-center">No buses registered.</td></tr>`;
            return;
        }

        tbody.innerHTML = list.map(b => `
            <tr>
                <td>${b.id}</td>
                <td><strong>${b.busName}</strong></td>
                <td>${b.busNumber}</td>
                <td>${b.operatorName}</td>
                <td>${b.busType.replace('_', ' ')}</td>
                <td>${b.totalSeats} seats</td>
                <td>
                    <button class="btn btn-sm btn-info text-white me-1" onclick="openEditBusModal(${b.id})"><i class="fas fa-edit"></i></button>
                    <button class="btn btn-sm ${b.status === 'ACTIVE' ? 'btn-warning' : 'btn-success'} me-1" onclick="toggleBusStatus(${b.id}, '${b.status}')">
                        <i class="fas ${b.status === 'ACTIVE' ? 'fa-ban' : 'fa-check'}"></i>
                    </button>
                    <button class="btn btn-sm btn-danger" onclick="deleteBusRow(${b.id})"><i class="fas fa-trash"></i></button>
                </td>
            </tr>
        `).join('');

        renderPagination('buses-pagination', pageData, loadBusesList);
    } catch (e) {
        tbody.innerHTML = `<tr><td colspan="7" class="text-center text-danger">Failed to load buses: ${e.message}</td></tr>`;
    }
}

async function openEditBusModal(id) {
    try {
        const bus = await api.get(`/admin/buses/${id}`);
        
        document.getElementById('bus-id-input').value = bus.id;
        document.getElementById('busName').value = bus.busName;
        document.getElementById('busNumber').value = bus.busNumber;
        document.getElementById('operatorName').value = bus.operatorName;
        document.getElementById('busType').value = bus.busType;
        document.getElementById('totalSeats').value = bus.totalSeats;
        document.getElementById('amenities').value = bus.amenities || '';

        document.getElementById('busModalLabel').innerText = 'Edit Bus';
        
        const modal = new bootstrap.Modal(document.getElementById('busModal'));
        modal.show();
    } catch (e) {
        showToast('Failed to load bus details: ' + e.message, 'error');
    }
}

// Reset form for "Add Bus"
window.openAddBusModal = function() {
    document.getElementById('bus-id-input').value = '';
    document.getElementById('bus-form').reset();
    document.getElementById('busModalLabel').innerText = 'Add Bus';
    const modal = new bootstrap.Modal(document.getElementById('busModal'));
    modal.show();
}

async function saveBusForm(e) {
    e.preventDefault();
    const id = document.getElementById('bus-id-input').value;
    
    const payload = {
        busName: document.getElementById('busName').value.trim(),
        busNumber: document.getElementById('busNumber').value.trim(),
        operatorName: document.getElementById('operatorName').value.trim(),
        busType: document.getElementById('busType').value,
        totalSeats: parseInt(document.getElementById('totalSeats').value),
        amenities: document.getElementById('amenities').value.trim()
    };

    try {
        if (id) { // Edit
            await api.put(`/admin/buses/${id}`, payload);
            showToast('Bus details updated!', 'success');
        } else { // Create
            await api.post('/admin/buses', payload);
            showToast('Bus added successfully!', 'success');
        }
        
        bootstrap.Modal.getInstance(document.getElementById('busModal')).hide();
        loadBusesList(busesCurrentPage);
    } catch (err) {
        showToast(err.message || 'Bus save failed.', 'error');
    }
}

async function toggleBusStatus(id, currentStatus) {
    const nextStatus = currentStatus === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    try {
        await api.patch(`/admin/buses/${id}/status?status=${nextStatus}`);
        showToast(`Bus is now ${nextStatus.toLowerCase()}`, 'success');
        loadBusesList(busesCurrentPage);
    } catch (e) {
        showToast(e.message, 'error');
    }
}

async function deleteBusRow(id) {
    if (!confirm('Are you sure you want to delete this bus? This action cannot be undone.')) return;
    try {
        await api.delete(`/admin/buses/${id}`);
        showToast('Bus deleted successfully.', 'success');
        loadBusesList(0);
    } catch (e) {
        showToast('Delete failed: ' + e.message, 'error');
    }
}

// ----------------- 3. ROUTES CRUD -----------------
let routesCurrentPage = 0;
let routesSearchQuery = '';

function setupRoutesCRUD() {
    loadRoutesList(0);

    const searchInput = document.getElementById('route-search-input');
    if (searchInput) {
        searchInput.addEventListener('input', debounce(e => {
            routesSearchQuery = e.target.value;
            loadRoutesList(0);
        }, 500));
    }

    const routeForm = document.getElementById('route-form');
    if (routeForm) {
        routeForm.addEventListener('submit', saveRouteForm);
    }
}

async function loadRoutesList(page) {
    routesCurrentPage = page;
    const tbody = document.getElementById('routes-tbody');
    tbody.innerHTML = `<tr><td colspan="6" class="text-center"><i class="fas fa-spinner fa-spin me-2"></i> Loading routes...</td></tr>`;

    try {
        const queryParams = `?page=${page}&size=10&query=${encodeURIComponent(routesSearchQuery)}`;
        const pageData = await api.get(`/admin/routes${queryParams}`);
        const list = pageData.content || [];

        if (list.length === 0) {
            tbody.innerHTML = `<tr><td colspan="6" class="text-center">No routes mapped.</td></tr>`;
            return;
        }

        tbody.innerHTML = list.map(r => `
            <tr>
                <td>${r.id}</td>
                <td><strong>${r.sourceCity}</strong></td>
                <td><strong>${r.destinationCity}</strong></td>
                <td>${r.distance} km</td>
                <td>${r.duration}</td>
                <td>
                    <button class="btn btn-sm btn-info text-white me-1" onclick="openEditRouteModal(${r.id}, '${r.sourceCity}', '${r.destinationCity}', ${r.distance}, '${r.duration}')"><i class="fas fa-edit"></i></button>
                    <button class="btn btn-sm btn-danger" onclick="deleteRouteRow(${r.id})"><i class="fas fa-trash"></i></button>
                </td>
            </tr>
        `).join('');

        renderPagination('routes-pagination', pageData, loadRoutesList);
    } catch (e) {
        tbody.innerHTML = `<tr><td colspan="6" class="text-center text-danger">Failed to load routes: ${e.message}</td></tr>`;
    }
}

window.openAddRouteModal = function() {
    document.getElementById('route-id-input').value = '';
    document.getElementById('route-form').reset();
    document.getElementById('routeModalLabel').innerText = 'Add Route';
    const modal = new bootstrap.Modal(document.getElementById('routeModal'));
    modal.show();
}

window.openEditRouteModal = function(id, src, dest, dist, dur) {
    document.getElementById('route-id-input').value = id;
    document.getElementById('sourceCity').value = src;
    document.getElementById('destinationCity').value = dest;
    document.getElementById('distance').value = dist;
    document.getElementById('duration').value = dur;

    document.getElementById('routeModalLabel').innerText = 'Edit Route';
    const modal = new bootstrap.Modal(document.getElementById('routeModal'));
    modal.show();
}

async function saveRouteForm(e) {
    e.preventDefault();
    const id = document.getElementById('route-id-input').value;
    
    const payload = {
        sourceCity: document.getElementById('sourceCity').value.trim(),
        destinationCity: document.getElementById('destinationCity').value.trim(),
        distance: parseFloat(document.getElementById('distance').value),
        duration: document.getElementById('duration').value.trim()
    };

    try {
        if (id) {
            await api.put(`/admin/routes/${id}`, payload);
            showToast('Route updated!', 'success');
        } else {
            await api.post('/admin/routes', payload);
            showToast('Route created successfully!', 'success');
        }
        bootstrap.Modal.getInstance(document.getElementById('routeModal')).hide();
        loadRoutesList(routesCurrentPage);
    } catch (err) {
        showToast(err.message || 'Route save failed.', 'error');
    }
}

async function deleteRouteRow(id) {
    if (!confirm('Delete route? Associated schedules will become invalid.')) return;
    try {
        await api.delete(`/admin/routes/${id}`);
        showToast('Route deleted.', 'success');
        loadRoutesList(0);
    } catch (e) {
        showToast(e.message, 'error');
    }
}

// ----------------- 4. SCHEDULES CRUD -----------------
let schedsCurrentPage = 0;
let schedsSearchQuery = '';

function setupSchedulesCRUD() {
    loadSchedulesList(0);
    loadBusAndRouteOptions();

    const searchInput = document.getElementById('sched-search-input');
    if (searchInput) {
        searchInput.addEventListener('input', debounce(e => {
            schedsSearchQuery = e.target.value;
            loadSchedulesList(0);
        }, 500));
    }

    const schedForm = document.getElementById('sched-form');
    if (schedForm) {
        schedForm.addEventListener('submit', saveScheduleForm);
    }
}

async function loadSchedulesList(page) {
    schedsCurrentPage = page;
    const tbody = document.getElementById('sched-tbody');
    tbody.innerHTML = `<tr><td colspan="9" class="text-center"><i class="fas fa-spinner fa-spin me-2"></i> Loading schedules...</td></tr>`;

    try {
        const queryParams = `?page=${page}&size=10&query=${encodeURIComponent(schedsSearchQuery)}`;
        const pageData = await api.get(`/admin/schedules${queryParams}`);
        const list = pageData.content || [];

        if (list.length === 0) {
            tbody.innerHTML = `<tr><td colspan="9" class="text-center">No travel schedules active.</td></tr>`;
            return;
        }

        tbody.innerHTML = list.map(s => `
            <tr>
                <td>${s.id}</td>
                <td><strong>${s.bus.operatorName}</strong><br><small class="text-muted">${s.bus.busNumber}</small></td>
                <td>${s.route.sourceCity} &rarr; ${s.route.destinationCity}</td>
                <td>${s.travelDate}</td>
                <td>${s.departureTime.substring(0, 5)}</td>
                <td>${s.arrivalTime.substring(0, 5)}</td>
                <td>₹${s.ticketPrice}</td>
                <td><span class="badge bg-info">${s.availableSeats}/${s.bus.totalSeats} seats</span></td>
                <td>
                    <button class="btn btn-sm btn-info text-white me-1" onclick="openEditScheduleModal(${s.id})"><i class="fas fa-edit"></i></button>
                    <button class="btn btn-sm btn-danger" onclick="deleteScheduleRow(${s.id})"><i class="fas fa-trash"></i></button>
                </td>
            </tr>
        `).join('');

        renderPagination('sched-pagination', pageData, loadSchedulesList);
    } catch (e) {
        tbody.innerHTML = `<tr><td colspan="9" class="text-center text-danger">Failed to load schedules: ${e.message}</td></tr>`;
    }
}

async function loadBusAndRouteOptions() {
    const busSelect = document.getElementById('busId');
    const routeSelect = document.getElementById('routeId');

    try {
        // Fetch all buses
        const busesPage = await api.get('/admin/buses?page=0&size=100');
        busSelect.innerHTML = '<option value="">Choose Bus</option>' + 
                busesPage.content.map(b => `<option value="${b.id}">${b.operatorName} (${b.busNumber}) - ${b.busType}</option>`).join('');

        // Fetch all routes
        const routesPage = await api.get('/admin/routes?page=0&size=100');
        routeSelect.innerHTML = '<option value="">Choose Route</option>' + 
                routesPage.content.map(r => `<option value="${r.id}">${r.sourceCity} to ${r.destinationCity} (${r.distance}km)</option>`).join('');
    } catch (e) {
        showToast('Dropdown options load failed.', 'error');
    }
}

window.openAddScheduleModal = function() {
    document.getElementById('sched-id-input').value = '';
    document.getElementById('sched-form').reset();
    document.getElementById('schedModalLabel').innerText = 'Create Travel Schedule';
    const modal = new bootstrap.Modal(document.getElementById('schedModal'));
    modal.show();
}

async function openEditScheduleModal(id) {
    try {
        const s = await api.get(`/admin/schedules/${id}`);
        
        document.getElementById('sched-id-input').value = s.id;
        document.getElementById('busId').value = s.busId;
        document.getElementById('routeId').value = s.routeId;
        document.getElementById('travelDate').value = s.travelDate;
        document.getElementById('departureTime').value = s.departureTime.substring(0, 5);
        document.getElementById('arrivalTime').value = s.arrivalTime.substring(0, 5);
        document.getElementById('ticketPrice').value = s.ticketPrice;
        document.getElementById('boardingPoint').value = s.boardingPoint || '';
        document.getElementById('droppingPoint').value = s.droppingPoint || '';

        document.getElementById('schedModalLabel').innerText = 'Edit Travel Schedule';
        const modal = new bootstrap.Modal(document.getElementById('schedModal'));
        modal.show();
    } catch (e) {
        showToast(e.message, 'error');
    }
}

async function saveScheduleForm(e) {
    e.preventDefault();
    const id = document.getElementById('sched-id-input').value;
    
    // Add seconds suffix for backend LocalTime parsing matching format HH:MM:SS
    const depTime = document.getElementById('departureTime').value + ':00';
    const arrTime = document.getElementById('arrivalTime').value + ':00';

    const payload = {
        busId: parseInt(document.getElementById('busId').value),
        routeId: parseInt(document.getElementById('routeId').value),
        travelDate: document.getElementById('travelDate').value,
        departureTime: depTime,
        arrivalTime: arrTime,
        ticketPrice: parseFloat(document.getElementById('ticketPrice').value),
        boardingPoint: document.getElementById('boardingPoint').value.trim(),
        droppingPoint: document.getElementById('droppingPoint').value.trim()
    };

    try {
        if (id) {
            await api.put(`/admin/schedules/${id}`, payload);
            showToast('Schedule updated!', 'success');
        } else {
            await api.post('/admin/schedules', payload);
            showToast('Travel schedule created!', 'success');
        }
        bootstrap.Modal.getInstance(document.getElementById('schedModal')).hide();
        loadSchedulesList(schedsCurrentPage);
    } catch (err) {
        showToast(err.message || 'Schedule save failed.', 'error');
    }
}

async function deleteScheduleRow(id) {
    if (!confirm('Remove this schedule? Booked tickets for this date will be orphaned.')) return;
    try {
        await api.delete(`/admin/schedules/${id}`);
        showToast('Schedule deleted successfully.', 'success');
        loadSchedulesList(0);
    } catch (e) {
        showToast(e.message, 'error');
    }
}

// ----------------- 5. BOOKINGS ADMIN -----------------
let bookingsCurrentPage = 0;
let bookingsSearchQuery = '';

function setupBookingsAdmin() {
    loadBookingsListAdmin(0);

    const searchInput = document.getElementById('booking-search-input');
    if (searchInput) {
        searchInput.addEventListener('input', debounce(e => {
            bookingsSearchQuery = e.target.value;
            loadBookingsListAdmin(0);
        }, 500));
    }
}

async function loadBookingsListAdmin(page) {
    bookingsCurrentPage = page;
    const tbody = document.getElementById('bookings-tbody');
    tbody.innerHTML = `<tr><td colspan="7" class="text-center"><i class="fas fa-spinner fa-spin me-2"></i> Loading bookings...</td></tr>`;

    try {
        const queryParams = `?page=${page}&size=10&query=${encodeURIComponent(bookingsSearchQuery)}`;
        const pageData = await api.get(`/admin/bookings${queryParams}`);
        const list = pageData.content || [];

        if (list.length === 0) {
            tbody.innerHTML = `<tr><td colspan="7" class="text-center">No bookings captured.</td></tr>`;
            return;
        }

        tbody.innerHTML = list.map(b => {
            const passengerNames = b.passengers.map(p => p.name).join(', ');
            return `
                <tr>
                    <td><strong>${b.bookingReference}</strong></td>
                    <td>${b.user.fullName}<br><small class="text-muted">${b.user.email}</small></td>
                    <td>${b.schedule.bus.operatorName}<br><small class="text-muted">${b.schedule.bus.busNumber}</small></td>
                    <td>${b.schedule.route.sourceCity} &rarr; ${b.schedule.route.destinationCity}<br><small class="text-muted">Date: ${b.schedule.travelDate}</small></td>
                    <td>${passengerNames} (Seats: ${b.seatNumbers.join(', ')})</td>
                    <td>₹${b.totalAmount}</td>
                    <td><span class="badge ${b.bookingStatus === 'CANCELLED' ? 'bg-danger' : 'bg-success'}">${b.bookingStatus}</span></td>
                </tr>
            `;
        }).join('');

        renderPagination('bookings-pagination', pageData, loadBookingsListAdmin);
    } catch (e) {
        tbody.innerHTML = `<tr><td colspan="7" class="text-center text-danger">Failed to load bookings: ${e.message}</td></tr>`;
    }
}

// ----------------- 6. SYSTEM AUDIT LOGS -----------------
async function loadAuditLogs(page) {
    const tbody = document.getElementById('logs-tbody');
    tbody.innerHTML = `<tr><td colspan="5" class="text-center"><i class="fas fa-spinner fa-spin me-2"></i> Loading logs...</td></tr>`;

    try {
        const pageData = await api.get(`/admin/audit-logs?page=${page}&size=10`);
        const list = pageData.content || [];

        if (list.length === 0) {
            tbody.innerHTML = `<tr><td colspan="5" class="text-center">No actions logged yet.</td></tr>`;
            return;
        }

        tbody.innerHTML = list.map(l => {
            const timestamp = l.timestamp.replace('T', ' ').substring(0, 19);
            return `
                <tr>
                    <td>${l.id}</td>
                    <td><span class="badge bg-secondary font-monospace">${l.action}</span></td>
                    <td><strong>${l.performedBy}</strong></td>
                    <td>${timestamp}</td>
                    <td>${l.description}</td>
                </tr>
            `;
        }).join('');

        renderPagination('logs-pagination', pageData, loadAuditLogs);
    } catch (e) {
        tbody.innerHTML = `<tr><td colspan="5" class="text-center text-danger">Failed to load audit logs: ${e.message}</td></tr>`;
    }
}

// ----------------- DYNAMIC PAGINATION RENDERER -----------------
function renderPagination(containerId, pageData, clickCallback) {
    const container = document.getElementById(containerId);
    if (!container) return;

    if (pageData.totalPages <= 1) {
        container.innerHTML = '';
        return;
    }

    const currentPage = pageData.number;
    const totalPages = pageData.totalPages;
    
    let html = `
        <nav aria-label="Page navigation">
            <ul class="pagination justify-content-center">
                <li class="page-item ${pageData.first ? 'disabled' : ''}">
                    <button class="page-link" onclick="window.triggerPageCallback('${containerId}', ${currentPage - 1})">Previous</button>
                </li>
    `;

    for (let i = 0; i < totalPages; i++) {
        html += `
            <li class="page-item ${i === currentPage ? 'active' : ''}">
                <button class="page-link" onclick="window.triggerPageCallback('${containerId}', ${i})">${i + 1}</button>
            </li>
        `;
    }

    html += `
                <li class="page-item ${pageData.last ? 'disabled' : ''}">
                    <button class="page-link" onclick="window.triggerPageCallback('${containerId}', ${currentPage + 1})">Next</button>
                </li>
            </ul>
        </nav>
    `;

    container.innerHTML = html;

    // Attach temporary callback on global window for pagination link triggers
    window.triggerPageCallback = function(cId, pageNum) {
        clickCallback(pageNum);
    };
}

// Helper Debounce
function debounce(func, wait) {
    let timeout;
    return function(...args) {
        const context = this;
        clearTimeout(timeout);
        timeout = setTimeout(() => func.apply(context, args), wait);
    };
}
