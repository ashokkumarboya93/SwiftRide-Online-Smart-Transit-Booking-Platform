/**
 * SwiftRide - Core Application JS
 * Shared API clients, Auth checking, and Notification systems.
 */

const API_BASE = '/api';

// Toast Utility
function showToast(message, type = 'info') {
    let container = document.getElementById('toast-container');
    if (!container) {
        container = document.createElement('div');
        container.id = 'toast-container';
        container.className = 'toast-container';
        document.body.appendChild(container);
    }

    const toast = document.createElement('div');
    toast.className = `toast-custom ${type}`;
    
    let iconClass = 'fa-info-circle';
    if (type === 'success') iconClass = 'fa-check-circle';
    if (type === 'error') iconClass = 'fa-exclamation-circle';

    toast.innerHTML = `
        <i class="fas ${iconClass}"></i>
        <div class="toast-message">${message}</div>
    `;

    container.appendChild(toast);

    setTimeout(() => {
        toast.style.opacity = '0';
        toast.style.transform = 'translateY(-20px)';
        setTimeout(() => toast.remove(), 300);
    }, 4000);
}

// Global API Fetch Wrapper
const api = {
    async request(url, options = {}) {
        const token = localStorage.getItem('swiftride_token');
        const headers = {
            'Content-Type': 'application/json',
            ...options.headers
        };

        if (token) {
            headers['Authorization'] = `Bearer ${token}`;
        }

        const config = {
            ...options,
            headers
        };

        try {
            const response = await fetch(`${API_BASE}${url}`, config);
            
            // Check for unauthorized access
            if (response.status === 401) {
                localStorage.removeItem('swiftride_token');
                localStorage.removeItem('swiftride_user');
                if (!window.location.pathname.endsWith('login.html')) {
                    window.location.href = '/login.html?message=Session expired, please login again';
                    return;
                }
            }

            const result = await response.json();
            
            if (!response.ok || !result.success) {
                throw new Error(result.message || 'Something went wrong');
            }

            return result.data;
        } catch (error) {
            console.error('API Error:', error.message);
            throw error;
        }
    },

    get(url, options = {}) {
        return this.request(url, { ...options, method: 'GET' });
    },

    post(url, body, options = {}) {
        return this.request(url, { ...options, method: 'POST', body: JSON.stringify(body) });
    },

    put(url, body, options = {}) {
        return this.request(url, { ...options, method: 'PUT', body: JSON.stringify(body) });
    },

    delete(url, options = {}) {
        return this.request(url, { ...options, method: 'DELETE' });
    },

    patch(url, body = {}, options = {}) {
        return this.request(url, { ...options, method: 'PATCH', body: JSON.stringify(body) });
    },

    async upload(url, file, options = {}) {
        const token = localStorage.getItem('swiftride_token');
        const formData = new FormData();
        formData.append('file', file);

        const headers = {};
        if (token) {
            headers['Authorization'] = `Bearer ${token}`;
        }

        try {
            const response = await fetch(`${API_BASE}${url}`, {
                method: 'POST',
                headers,
                body: formData
            });

            if (response.status === 401) {
                localStorage.removeItem('swiftride_token');
                localStorage.removeItem('swiftride_user');
                window.location.href = '/login.html';
                return;
            }

            const result = await response.json();
            if (!response.ok || !result.success) {
                throw new Error(result.message || 'File upload failed');
            }
            return result.data;
        } catch (error) {
            console.error('File Upload Error:', error.message);
            throw error;
        }
    }
};

// Auth Helper Functions
const auth = {
    getToken() {
        return localStorage.getItem('swiftride_token');
    },
    getUser() {
        const userStr = localStorage.getItem('swiftride_user');
        return userStr ? JSON.parse(userStr) : null;
    },
    isLoggedIn() {
        return !!this.getToken();
    },
    isAdmin() {
        const user = this.getUser();
        return user && user.role === 'ADMIN';
    },
    logout() {
        localStorage.removeItem('swiftride_token');
        localStorage.removeItem('swiftride_user');
        showToast('Logged out successfully', 'success');
        setTimeout(() => {
            window.location.href = '/index.html';
        }, 1000);
    }
};

// Shared Header Navigation Setup
document.addEventListener('DOMContentLoaded', () => {
    setupHeaderNavbar();
});

// Notification Helper
const notifications = {
    getAll() {
        const stored = localStorage.getItem('swiftride_notifications');
        const defaultList = [
            { id: 1, title: 'Welcome to SwiftRide!', desc: 'Book smarter and travel faster with our premium booking console.', time: 'Just now' },
            { id: 2, title: 'Initial Travel Routes Seeded', desc: 'Schedules for Bangalore, Chennai, Hyderabad, Delhi and Jaipur are active.', time: '10 mins ago' }
        ];
        if (!stored) {
            localStorage.setItem('swiftride_notifications', JSON.stringify(defaultList));
            return defaultList;
        }
        return JSON.parse(stored);
    },
    add(title, desc) {
        const list = this.getAll();
        const newNotif = {
            id: Date.now(),
            title,
            desc,
            time: 'Just now'
        };
        list.unshift(newNotif);
        localStorage.setItem('swiftride_notifications', JSON.stringify(list));
        setupHeaderNavbar(); // Refresh navbar badge
    }
};

function setupHeaderNavbar() {
    const navbar = document.getElementById('main-navbar-nav');
    if (!navbar) return;

    const isLoggedIn = auth.isLoggedIn();
    const user = auth.getUser();
    const isAdmin = auth.isAdmin();

    let navContent = `
        <li class="nav-item"><a class="nav-link nav-link-custom" href="/index.html"><i class="fas fa-home me-1"></i> Home</a></li>
        <li class="nav-item"><a class="nav-link nav-link-custom" href="/index.html#popular-routes"><i class="fas fa-route me-1"></i> Routes</a></li>
    `;

    if (isLoggedIn) {
        const notifList = notifications.getAll();
        const avatarUrl = user.profileImage || `https://ui-avatars.com/api/?name=${encodeURIComponent(user.fullName)}&background=4361ee&color=fff&size=64&bold=true`;

        navContent += `
            <!-- Notifications Dropdown -->
            <li class="nav-item dropdown ms-lg-3">
                <div class="notification-bell-wrapper dropdown-toggle" data-bs-toggle="dropdown" aria-expanded="false" id="notifDropdownBtn">
                    <i class="fas fa-bell text-secondary" style="font-size: 1.2rem;"></i>
                    ${notifList.length > 0 ? '<span class="notification-badge"></span>' : ''}
                </div>
                <div class="dropdown-menu dropdown-menu-end dropdown-menu-custom notification-dropdown" aria-labelledby="notifDropdownBtn">
                    <div class="px-3 py-2 border-bottom d-flex justify-content-between align-items-center">
                        <strong class="text-dark small">Notifications</strong>
                        <span class="badge bg-primary font-size-xs">${notifList.length} New</span>
                    </div>
                    <div class="notif-items-list">
                        ${notifList.map(n => `
                            <div class="notification-item">
                                <div class="notification-title">${n.title}</div>
                                <div class="notification-desc">${n.desc}</div>
                                <span class="notification-time">${n.time}</span>
                            </div>
                        `).join('')}
                    </div>
                </div>
            </li>

            <!-- User Profile Dropdown Menu -->
            <li class="nav-item dropdown ms-lg-3 mt-2 mt-lg-0">
                <a class="nav-link p-0 dropdown-toggle d-flex align-items-center gap-2 border-0" href="#" id="profileDropdownBtn" role="button" data-bs-toggle="dropdown" aria-expanded="false">
                    <img src="${avatarUrl}" class="nav-avatar" alt="Avatar">
                    <span class="d-lg-none text-dark font-weight-bold">${user.fullName.split(' ')[0]}</span>
                </a>
                <ul class="dropdown-menu dropdown-menu-end dropdown-menu-custom" aria-labelledby="profileDropdownBtn">
                    <li class="px-3 py-2 border-bottom mb-2 d-none d-lg-block">
                        <div class="font-weight-bold text-dark text-truncate" style="max-width: 180px;">${user.fullName}</div>
                        <small class="text-muted text-truncate d-block" style="max-width: 180px;">${user.email}</small>
                    </li>
                    <li><a class="dropdown-item dropdown-item-custom" href="/profile.html"><i class="fas fa-user-circle"></i> My Profile</a></li>
                    <li><a class="dropdown-item dropdown-item-custom" href="/my-bookings.html"><i class="fas fa-history"></i> My Bookings</a></li>
                    ${isAdmin ? `
                        <li><hr class="dropdown-divider"></li>
                        <li><a class="dropdown-item dropdown-item-custom text-primary font-weight-bold" href="/admin/dashboard.html"><i class="fas fa-user-shield text-primary"></i> Admin Console</a></li>
                    ` : ''}
                    <li><hr class="dropdown-divider"></li>
                    <li><button class="dropdown-item dropdown-item-custom text-danger border-0 w-100 text-start" onclick="auth.logout()"><i class="fas fa-sign-out-alt text-danger"></i> Logout</button></li>
                </ul>
            </li>
        `;
    } else {
        navContent += `
            <li class="nav-item ms-lg-auto mt-2 mt-lg-0">
                <a class="btn btn-custom-outline me-2" href="/login.html"><i class="fas fa-sign-in-alt me-1"></i> Login</a>
                <a class="btn btn-custom" href="/register.html"><i class="fas fa-user-plus me-1"></i> Register</a>
            </li>
        `;
    }

    navbar.innerHTML = navContent;
}

// Query Parameter Helper
function getQueryParam(param) {
    const urlParams = new URLSearchParams(window.location.search);
    return urlParams.get(param);
}

// Display Toast Alert on page redirect if requested
const redirectMsg = getQueryParam('message');
if (redirectMsg) {
    setTimeout(() => showToast(redirectMsg, 'info'), 500);
}
