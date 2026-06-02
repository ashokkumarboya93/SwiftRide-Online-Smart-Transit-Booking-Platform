/**
 * SwiftRide - Search JS
 * Manages search widgets, result lists, sorting, filtering, and autocomplete features.
 */

document.addEventListener('DOMContentLoaded', () => {
    // Autocomplete triggers
    const sourceInput = document.getElementById('source-input');
    const destInput = document.getElementById('dest-input');

    if (sourceInput) {
        setupAutocomplete(sourceInput, '/search/routes/sources');
    }
    if (destInput) {
        setupAutocomplete(destInput, '/search/routes/destinations');
    }

    // Popular Routes landing list
    const popularContainer = document.getElementById('popular-routes-list');
    if (popularContainer) {
        loadPopularRoutes();
    }

    // Search results list page setup
    const searchResultsContainer = document.getElementById('search-results-list');
    if (searchResultsContainer) {
        initializeSearchResults();
    }
});

// Autocomplete Setup
async function setupAutocomplete(inputElement, apiUrl) {
    try {
        const cities = await api.get(apiUrl);
        
        inputElement.addEventListener('input', function() {
            const val = this.value;
            closeAllLists();
            if (!val) return false;
            
            const listDiv = document.createElement('div');
            listDiv.setAttribute('id', this.id + 'autocomplete-list');
            listDiv.setAttribute('class', 'autocomplete-items');
            this.parentNode.appendChild(listDiv);
            
            cities.forEach(city => {
                const index = city.toLowerCase().indexOf(val.toLowerCase());
                if (index !== -1) {
                    const matchDiv = document.createElement('div');
                    const before = city.substring(0, index);
                    const match = city.substring(index, index + val.length);
                    const after = city.substring(index + val.length);
                    matchDiv.innerHTML = `${before}<strong>${match}</strong>${after}`;
                    matchDiv.innerHTML += `<input type='hidden' value='${city}'>`;
                    
                    matchDiv.addEventListener('click', function() {
                        inputElement.value = this.getElementsByTagName('input')[0].value;
                        closeAllLists();
                    });
                    listDiv.appendChild(matchDiv);
                }
            });
        });

        // Close dropdowns on document click
        document.addEventListener('click', e => {
            if (e.target !== inputElement) {
                closeAllLists();
            }
        });
    } catch (e) {
        console.error('Failed to load autocompletions:', e);
    }
}

function closeAllLists() {
    const items = document.getElementsByClassName('autocomplete-items');
    for (let i = 0; i < items.length; i++) {
        items[i].parentNode.removeChild(items[i]);
    }
}

// Load Popular Routes cards on landing page
async function loadPopularRoutes() {
    const popularContainer = document.getElementById('popular-routes-list');
    try {
        const routes = await api.get('/search/routes/popular');
        
        if (routes.length === 0) {
            popularContainer.innerHTML = `<p class="text-center text-muted">No active routes available yet.</p>`;
            return;
        }

        popularContainer.innerHTML = routes.map((route, index) => {
            // Pick a placeholder banner image index for diversity
            const bgImage = `https://images.unsplash.com/photo-${1500000000000 + (index * 100000)}?auto=format&fit=crop&w=400&q=80`;
            const fallbackBgs = [
                'https://images.unsplash.com/photo-1544620347-c4fd4a3d5957?auto=format&fit=crop&w=600&q=80', // bus
                'https://images.unsplash.com/photo-1570129476815-ba368ac77013?auto=format&fit=crop&w=600&q=80', // highway
                'https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?auto=format&fit=crop&w=600&q=80', // mountains
                'https://images.unsplash.com/photo-1507525428034-b723cf961d3e?auto=format&fit=crop&w=600&q=80'  // ocean
            ];

            return `
                <div class="col-md-6 col-lg-3 mb-4">
                    <div class="route-card" onclick="selectPopularRoute('${route.sourceCity}', '${route.destinationCity}')" style="cursor: pointer;">
                        <div class="route-img" style="background-image: url('${fallbackBgs[index % fallbackBgs.length]}')">
                            <div class="route-overlay">
                                <h5 class="m-0">${route.sourceCity} &rarr; ${route.destinationCity}</h5>
                            </div>
                        </div>
                        <div class="route-body">
                            <div class="d-flex justify-content-between align-items-center">
                                <span class="text-muted"><i class="fas fa-route me-1"></i> ${route.distance} km</span>
                                <span class="badge bg-primary px-3 py-2">View Buses</span>
                            </div>
                        </div>
                    </div>
                </div>
            `;
        }).join('');
    } catch (e) {
        popularContainer.innerHTML = `<p class="text-center text-muted">Unable to load routes.</p>`;
    }
}

function selectPopularRoute(source, destination) {
    const sourceInput = document.getElementById('source-input');
    const destInput = document.getElementById('dest-input');
    const dateInput = document.getElementById('date-input');

    if (sourceInput && destInput) {
        sourceInput.value = source;
        destInput.value = destination;
        
        // Auto select tomorrow's date if empty
        const tomorrow = new Date();
        tomorrow.setDate(tomorrow.getDate() + 1);
        const yyyy = tomorrow.getFullYear();
        const mm = String(tomorrow.getMonth() + 1).padStart(2, '0');
        const dd = String(tomorrow.getDate()).padStart(2, '0');
        
        if (dateInput) {
            dateInput.value = `${yyyy}-${mm}-${dd}`;
        }
        
        // Scroll to search button
        document.getElementById('search-bus-btn').focus();
        showToast(`Selected route: ${source} to ${destination}. Press Search!`, 'success');
    }
}

// ----------------- RESULTS PAGE LOGIC -----------------
let searchData = {
    source: '',
    destination: '',
    date: '',
    allSchedules: [],
    filteredSchedules: []
};

async function initializeSearchResults() {
    searchData.source = getQueryParam('source');
    searchData.destination = getQueryParam('destination');
    searchData.date = getQueryParam('date');

    if (!searchData.source || !searchData.destination || !searchData.date) {
        window.location.href = '/index.html';
        return;
    }

    // Set page header details
    document.getElementById('header-source').innerText = searchData.source;
    document.getElementById('header-dest').innerText = searchData.destination;
    document.getElementById('header-date').innerText = formatDateString(searchData.date);

    // Bind listeners
    document.getElementById('sort-select').addEventListener('change', handleSorting);
    
    // Bind filter checkboxes
    document.querySelectorAll('.bus-type-checkbox').forEach(cb => {
        cb.addEventListener('change', applyFiltersAndRender);
    });
    
    document.getElementById('price-range').addEventListener('input', function() {
        document.getElementById('price-range-val').innerText = '₹' + this.value;
        applyFiltersAndRender();
    });

    await fetchSchedules();
}

async function fetchSchedules() {
    const listContainer = document.getElementById('search-results-list');
    
    // Render skeleton loaders
    renderSkeletons(listContainer, 3);

    try {
        const queryParams = `?source=${encodeURIComponent(searchData.source)}&destination=${encodeURIComponent(searchData.destination)}&date=${searchData.date}`;
        const schedules = await api.get(`/search/buses${queryParams}`);
        
        searchData.allSchedules = schedules;
        searchData.filteredSchedules = [...schedules];

        // Setup price range slider max
        if (schedules.length > 0) {
            const prices = schedules.map(s => s.ticketPrice);
            const maxPrice = Math.max(...prices);
            const minPrice = Math.min(...prices);
            
            const slider = document.getElementById('price-range');
            slider.min = Math.floor(minPrice);
            slider.max = Math.ceil(maxPrice);
            slider.value = slider.max;
            document.getElementById('price-range-val').innerText = '₹' + slider.max;
        }

        applyFiltersAndRender();
    } catch (e) {
        listContainer.innerHTML = `
            <div class="text-center py-5">
                <i class="fas fa-exclamation-triangle fa-3x text-warning mb-3"></i>
                <h5>Search Error</h5>
                <p class="text-muted">${e.message || 'Failed to fetch schedules.'}</p>
                <a href="/index.html" class="btn btn-custom mt-3">Back to Search</a>
            </div>
        `;
    }
}

function applyFiltersAndRender() {
    const listContainer = document.getElementById('search-results-list');
    
    // 1. Get bus type filters
    const checkedTypes = Array.from(document.querySelectorAll('.bus-type-checkbox:checked')).map(cb => cb.value);
    
    // 2. Get price filter
    const maxPriceVal = parseFloat(document.getElementById('price-range').value);

    // Apply filters
    searchData.filteredSchedules = searchData.allSchedules.filter(s => {
        // Bus type matches
        const typeMatch = checkedTypes.length === 0 || checkedTypes.includes(s.bus.busType);
        // Price matches
        const priceMatch = s.ticketPrice <= maxPriceVal;
        
        return typeMatch && priceMatch;
    });

    // Handle sort state
    const sortVal = document.getElementById('sort-select').value;
    sortSchedules(sortVal);

    renderSchedulesList(listContainer);
}

function sortSchedules(sortType) {
    if (sortType === 'price_asc') {
        searchData.filteredSchedules.sort((a, b) => a.ticketPrice - b.ticketPrice);
    } else if (sortType === 'price_desc') {
        searchData.filteredSchedules.sort((a, b) => b.ticketPrice - a.ticketPrice);
    } else if (sortType === 'departure_asc') {
        searchData.filteredSchedules.sort((a, b) => a.departureTime.localeCompare(b.departureTime));
    } else if (sortType === 'seats_desc') {
        searchData.filteredSchedules.sort((a, b) => b.availableSeats - a.availableSeats);
    }
}

function handleSorting() {
    applyFiltersAndRender();
}

function renderSchedulesList(container) {
    if (searchData.filteredSchedules.length === 0) {
        container.innerHTML = `
            <div class="text-center py-5 bg-white rounded-3 shadow-sm border mt-3">
                <img src="https://illustrations.popsy.co/blue/no-messages.svg" style="height: 160px; margin-bottom: 20px;" alt="No buses found">
                <h5>No Buses Available</h5>
                <p class="text-muted">Try adjusting your filters or search criteria.</p>
            </div>
        `;
        return;
    }

    container.innerHTML = searchData.filteredSchedules.map(schedule => {
        const amenitiesList = schedule.bus.amenities 
                ? schedule.bus.amenities.split(',').map(a => `<span class="badge bg-light text-dark border me-1 mb-1"><i class="fas fa-check text-success me-1"></i>${a.trim()}</span>`).join('')
                : 'Standard travel amenities';

        const formatType = schedule.bus.busType.replace('_', ' ');

        return `
            <div class="bus-card">
                <div class="row align-items-center">
                    <div class="col-lg-4 mb-3 mb-lg-0">
                        <div class="bus-operator">${schedule.bus.operatorName}</div>
                        <div class="mt-1">
                            <span class="bus-info-pill">${formatType}</span>
                            <span class="text-muted small">${schedule.bus.busNumber}</span>
                        </div>
                        <div class="mt-3 small text-muted">
                            ${amenitiesList}
                        </div>
                    </div>
                    
                    <div class="col-md-8 col-lg-5 mb-3 mb-lg-0">
                        <div class="d-flex justify-content-between align-items-center text-center">
                            <div>
                                <div class="bus-time">${formatTime(schedule.departureTime)}</div>
                                <div class="text-muted small">${schedule.route.sourceCity}</div>
                            </div>
                            
                            <div class="px-2">
                                <div class="bus-duration">${schedule.route.duration}</div>
                                <div class="text-light small mt-1">${schedule.route.distance} km</div>
                            </div>
                            
                            <div>
                                <div class="bus-time">${formatTime(schedule.arrivalTime)}</div>
                                <div class="text-muted small">${schedule.route.destinationCity}</div>
                            </div>
                        </div>
                    </div>
                    
                    <div class="col-md-4 col-lg-3 text-md-end">
                        <div class="text-muted small">Fare starts at</div>
                        <div class="bus-price mb-2">₹${schedule.ticketPrice.toFixed(2)}</div>
                        <div class="text-success small mb-3"><i class="fas fa-chair me-1"></i> ${schedule.availableSeats} seats left</div>
                        
                        <a href="/seat-selection.html?scheduleId=${schedule.id}" class="btn btn-custom w-100">Select Seats</a>
                    </div>
                </div>
            </div>
        `;
    }).join('');
}

// Helpers
function formatTime(timeStr) {
    if (!timeStr) return '';
    const parts = timeStr.split(':');
    let hours = parseInt(parts[0]);
    const minutes = parts[1];
    const ampm = hours >= 12 ? 'PM' : 'AM';
    hours = hours % 12;
    hours = hours ? hours : 12; // 0 should be 12
    return `${hours}:${minutes} ${ampm}`;
}

function formatDateString(dateStr) {
    if (!dateStr) return '';
    const date = new Date(dateStr);
    return date.toLocaleDateString('en-IN', { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' });
}

function renderSkeletons(container, count) {
    let html = '';
    for (let i = 0; i < count; i++) {
        html += `
            <div class="bus-card skeleton">
                <div class="row">
                    <div class="col-md-4">
                        <div class="skeleton-title" style="width: 70%"></div>
                        <div class="skeleton-text" style="width: 40%"></div>
                    </div>
                    <div class="col-md-5">
                        <div class="skeleton-title" style="width: 100%"></div>
                    </div>
                    <div class="col-md-3">
                        <div class="skeleton-title" style="width: 60%"></div>
                        <div class="skeleton-text" style="width: 100%"></div>
                    </div>
                </div>
            </div>
        `;
    }
    container.innerHTML = html;
}
