/**
 * SwiftRide - User Profile JS
 * Controls user text updates, password alterations, and picture uploading.
 */

document.addEventListener('DOMContentLoaded', () => {
    if (!auth.isLoggedIn()) {
        window.location.href = '/login.html';
        return;
    }

    loadUserProfile();

    const profileForm = document.getElementById('profile-update-form');
    if (profileForm) {
        profileForm.addEventListener('submit', updateProfileInfo);
    }

    const imageInput = document.getElementById('profile-image-input');
    if (imageInput) {
        imageInput.addEventListener('change', uploadProfileImage);
    }
});

async function loadUserProfile() {
    try {
        const user = await api.get('/user/profile');
        
        // Update input fields
        document.getElementById('profile-name').value = user.fullName;
        document.getElementById('profile-email').value = user.email; // Email is disabled
        document.getElementById('profile-phone').value = user.phoneNumber;

        // Render Profile Image
        updateProfileImageElements(user.profileImage, user.fullName);
    } catch (e) {
        showToast('Failed to load profile details: ' + e.message, 'error');
    }
}

function updateProfileImageElements(imgPath, fullName) {
    const avatarImg = document.getElementById('profile-avatar');
    if (!avatarImg) return;

    if (imgPath) {
        avatarImg.src = imgPath;
    } else {
        // Initials fallback
        const initials = fullName.split(' ').map(n => n[0]).join('').substring(0, 2).toUpperCase();
        avatarImg.src = `https://ui-avatars.com/api/?name=${encodeURIComponent(fullName)}&background=4361ee&color=fff&size=128&bold=true`;
    }
}

async function updateProfileInfo(e) {
    e.preventDefault();

    const fullName = document.getElementById('profile-name').value.trim();
    const phoneNumber = document.getElementById('profile-phone').value.trim();
    const currentPassword = document.getElementById('profile-current-password').value;
    const newPassword = document.getElementById('profile-new-password').value;
    
    const submitBtn = document.getElementById('profile-submit-btn');
    const originalText = submitBtn.innerHTML;

    if (!fullName || !phoneNumber) {
        showToast('Name and phone number are required.', 'error');
        return;
    }

    // Check password fields combo validation
    if (currentPassword || newPassword) {
        if (!currentPassword || !newPassword) {
            showToast('Both current and new password are required to change passwords.', 'error');
            return;
        }
        if (newPassword.length < 6) {
            showToast('New password must be at least 6 characters.', 'error');
            return;
        }
    }

    submitBtn.disabled = true;
    submitBtn.innerHTML = `<i class="fas fa-spinner fa-spin me-2"></i> Saving...`;

    try {
        const payload = {
            fullName,
            phoneNumber
        };

        if (currentPassword && newPassword) {
            payload.currentPassword = currentPassword;
            payload.newPassword = newPassword;
        }

        const updatedUser = await api.put('/user/profile', payload);
        
        // Update storage
        localStorage.setItem('swiftride_user', JSON.stringify(updatedUser));
        
        showToast('Profile updated successfully!', 'success');
        
        // Clear password inputs
        document.getElementById('profile-current-password').value = '';
        document.getElementById('profile-new-password').value = '';
        
        // Update header navbar greetings
        setupHeaderNavbar();
        
        // Refresh values
        loadUserProfile();
    } catch (err) {
        showToast(err.message || 'Profile save failed.', 'error');
    } finally {
        submitBtn.disabled = false;
        submitBtn.innerHTML = originalText;
    }
}

async function uploadProfileImage() {
    const fileInput = document.getElementById('profile-image-input');
    const file = fileInput.files[0];
    if (!file) return;

    // Type validation
    if (!file.type.match('image.*')) {
        showToast('Please select a valid image file (PNG/JPG/JPEG).', 'error');
        return;
    }

    // Size validation (Max 2MB)
    if (file.size > 2 * 1024 * 1024) {
        showToast('Image size should be less than 2MB.', 'error');
        return;
    }

    showToast('Uploading profile photo...', 'info');

    try {
        const updatedUser = await api.upload('/user/profile/image', file);
        
        // Update storage
        localStorage.setItem('swiftride_user', JSON.stringify(updatedUser));
        
        showToast('Profile picture uploaded!', 'success');
        
        // Update rendering
        updateProfileImageElements(updatedUser.profileImage, updatedUser.fullName);
    } catch (e) {
        showToast('Upload failed: ' + e.message, 'error');
    }
}
