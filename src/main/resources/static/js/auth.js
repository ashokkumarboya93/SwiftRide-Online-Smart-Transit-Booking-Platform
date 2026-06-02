/**
 * SwiftRide - Auth JS
 * Handlers for logging in and registering users.
 */

document.addEventListener('DOMContentLoaded', () => {
    const loginForm = document.getElementById('login-form');
    const registerForm = document.getElementById('register-form');

    if (loginForm) {
        loginForm.addEventListener('submit', handleLogin);
    }

    if (registerForm) {
        registerForm.addEventListener('submit', handleRegister);
    }
});

async function handleLogin(e) {
    e.preventDefault();

    const email = document.getElementById('email').value.trim();
    const password = document.getElementById('password').value;
    const submitBtn = document.getElementById('login-submit-btn');

    if (!email || !password) {
        showToast('Please enter both email and password', 'error');
        return;
    }

    // Show loading spinner
    const originalText = submitBtn.innerHTML;
    submitBtn.disabled = true;
    submitBtn.innerHTML = `<i class="fas fa-spinner fa-spin me-2"></i> Signing In...`;

    try {
        const responseData = await api.post('/auth/login', { email, password });
        
        // Save to local storage
        localStorage.setItem('swiftride_token', responseData.token);
        localStorage.setItem('swiftride_user', JSON.stringify(responseData.user));

        showToast('Signed in successfully!', 'success');

        // Redirect based on role
        setTimeout(() => {
            if (responseData.user.role === 'ADMIN') {
                window.location.href = '/admin/dashboard.html';
            } else {
                window.location.href = '/index.html';
            }
        }, 1000);
    } catch (error) {
        showToast(error.message || 'Login failed. Please check credentials.', 'error');
        submitBtn.disabled = false;
        submitBtn.innerHTML = originalText;
    }
}

async function handleRegister(e) {
    e.preventDefault();

    const fullName = document.getElementById('fullName').value.trim();
    const email = document.getElementById('email').value.trim();
    const phoneNumber = document.getElementById('phoneNumber').value.trim();
    const password = document.getElementById('password').value;
    const confirmPassword = document.getElementById('confirmPassword').value;
    const submitBtn = document.getElementById('register-submit-btn');

    if (!fullName || !email || !phoneNumber || !password || !confirmPassword) {
        showToast('Please fill in all fields', 'error');
        return;
    }

    if (password !== confirmPassword) {
        showToast('Passwords do not match', 'error');
        return;
    }

    if (password.length < 6) {
        showToast('Password must be at least 6 characters long', 'error');
        return;
    }

    if (phoneNumber.length < 10) {
        showToast('Please enter a valid phone number', 'error');
        return;
    }

    // Show loading spinner
    const originalText = submitBtn.innerHTML;
    submitBtn.disabled = true;
    submitBtn.innerHTML = `<i class="fas fa-spinner fa-spin me-2"></i> Registering...`;

    try {
        const responseData = await api.post('/auth/register', {
            fullName,
            email,
            phoneNumber,
            password,
            confirmPassword
        });

        // Save to local storage
        localStorage.setItem('swiftride_token', responseData.token);
        localStorage.setItem('swiftride_user', JSON.stringify(responseData.user));

        showToast('Account registered successfully!', 'success');

        setTimeout(() => {
            window.location.href = '/index.html';
        }, 1000);
    } catch (error) {
        showToast(error.message || 'Registration failed. Try again.', 'error');
        submitBtn.disabled = false;
        submitBtn.innerHTML = originalText;
    }
}
