// Determine backend URL based on where the frontend is running
const isLocal = window.location.hostname === 'localhost' || window.location.hostname === '127.0.0.1';
const API_BASE = isLocal ? "http://localhost:8081/api" : "https://YOUR_RENDER_BACKEND_URL.onrender.com/api";
// Removed Demo Mode functionality

const api = {
    async fetchWithTimeout(url, options, timeout = 5000) {
        // ... (unchanged)

        const controller = new AbortController();
        const id = setTimeout(() => controller.abort(), timeout);
        const response = await fetch(url, {
            ...options,
            signal: controller.signal
        });
        clearTimeout(id);
        return response;
    },

    async safeFetch(endpoint, options = {}, retries = 1) {
        return this.fetch(endpoint, options, retries);
    },

    async fetch(endpoint, options = {}, retries = 1) {
        // No demo interception in production
        const url = `${API_BASE}${endpoint}`;
        const headers = {
            'Content-Type': 'application/json',
            'X-Session-ID': localStorage.getItem('sessionId') || '',
            ...options.headers
        };


        if (endpoint.startsWith('/admin/')) {
            headers['X-ADMIN-KEY'] = 'admin123';
        }

        try {
            const response = await this.fetchWithTimeout(url, { ...options, headers }, 10000);
            
            if (response.status === 401 || response.status === 403) {
                const data = await response.json().catch(() => ({}));
                if (response.status === 401) this.logout();
                throw new Error(data.message || "Unauthorized access.");
            }

            if (!response.ok) {
                const data = await response.json().catch(() => ({}));
                throw new Error(data.message || "Server error occurred");
            }

            return await response.json();
        } catch (err) {
            if (err.name === 'AbortError' || err.message.includes('Failed to fetch')) {
                const msg = "Server not responding. Please check your connection.";
                console.error(msg);
                throw new Error(msg);
            }
            if (retries > 0 && !err.message.includes('401') && !err.message.includes('403')) {
                await new Promise(r => setTimeout(r, 1000));
                return this.fetch(endpoint, options, retries - 1);
            }
            throw err;
        }
    },

    checkAuth() {
        const studentData = localStorage.getItem('student');
        const adminData = localStorage.getItem('adminData');
        const path = window.location.pathname.toLowerCase();
        const isPublicPage = path.includes('login.html') || path.includes('register.html');
        const isAdminPage = path.endsWith('admin.html') || path.endsWith('/admin');

        if (isAdminPage && !adminData) {
            window.location.href = 'login.html';
            return null;
        }

        if (!isPublicPage && !studentData && !adminData) {
            window.location.href = 'login.html';
            return null;
        }

        return adminData ? JSON.parse(adminData) : (studentData ? JSON.parse(studentData) : null);
    },

    logout() {
        localStorage.clear();
        window.location.href = 'login.html';
    }
};

api.checkAuth();

