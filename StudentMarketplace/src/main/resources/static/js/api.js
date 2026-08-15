const API_BASE = "/api";

const TokenManager = {
    getToken: () => localStorage.getItem("token"),
    setToken: (token) => localStorage.setItem("token", token),
    clearToken: () => localStorage.removeItem("token"),
    getUserId: () => localStorage.getItem("userId"),
    setUserId: (userId) => localStorage.setItem("userId", userId),
    clearUserId: () => localStorage.removeItem("userId"),
    isAuthenticated: () => !!localStorage.getItem("token")
};

const API = {
    request: async (endpoint, options = {}) => {
        const headers = { ...options.headers };

        if (options.body !== undefined && !(options.body instanceof FormData) && !headers["Content-Type"]) {
            headers["Content-Type"] = "application/json";
        }

        const token = TokenManager.getToken();
        if (token) {
            headers.Authorization = `Bearer ${token}`;
        }

        const response = await fetch(`${API_BASE}${endpoint}`, {
            ...options,
            headers
        });

        const contentType = response.headers.get("content-type") || "";
        const payload = response.status === 204
            ? null
            : contentType.includes("application/json")
                ? await response.json()
                : await response.text();

        if (!response.ok) {
            if (response.status === 401) {
                TokenManager.clearToken();
                TokenManager.clearUserId();
                window.location.href = "/pages/login.html";
            }

            const message = typeof payload === "object" && payload !== null
                ? payload.message || payload.error || `API Error: ${response.status}`
                : payload || `API Error: ${response.status}`;
            throw new Error(message);
        }

        return payload;
    },

    get: (endpoint) => API.request(endpoint, { method: "GET" }),
    post: (endpoint, data) => API.request(endpoint, { method: "POST", body: JSON.stringify(data) }),
    put: (endpoint, data) => API.request(endpoint, { method: "PUT", body: JSON.stringify(data) }),
    delete: (endpoint) => API.request(endpoint, { method: "DELETE" })
};

const UI = {
    showAlert: (message, type = "success") => {
        let stack = document.querySelector(".alert-stack");
        if (!stack) {
            stack = document.createElement("div");
            stack.className = "alert-stack";
            document.body.appendChild(stack);
        }

        const alert = document.createElement("div");
        alert.className = `alert alert-${type}`;
        alert.textContent = message;
        stack.appendChild(alert);

        setTimeout(() => {
            alert.remove();
            if (!stack.childElementCount) {
                stack.remove();
            }
        }, 3500);
    },

    showLoading: (element, message = "Loading...") => {
        element.innerHTML = `<div class="loading">${message}</div>`;
    },

    showSkeletonGrid: (element, count = 6) => {
        element.innerHTML = `<div class="skeleton-grid">${Array.from({ length: count }, () => '<div class="skeleton-card"></div>').join("")}</div>`;
    },

    redirectTo: (page) => {
        window.location.href = page;
    },

    setButtonLoading: (button, isLoading, loadingText = "Please wait...") => {
        if (!button) return;
        if (!button.dataset.originalText) {
            button.dataset.originalText = button.innerHTML;
        }
        button.disabled = isLoading;
        button.innerHTML = isLoading ? loadingText : button.dataset.originalText;
    },

    renderHeader: () => {
        const header = document.getElementById("site-header");
        if (!header) return;

        const currentPath = window.location.pathname;
        const isAuthenticated = TokenManager.isAuthenticated();
        const isAuthPage = currentPath.includes("/pages/login.html") || currentPath.includes("/pages/register.html");
        const activeKey = document.body.dataset.page || "";

        const navItems = [
            { key: "home", label: "Browse", href: "/", auth: false },
            { key: "listings", label: "My Listings", href: "/pages/products.html", auth: true },
            { key: "sell", label: "Sell", href: "/pages/add-product.html", auth: true },
            { key: "orders", label: "Orders", href: "/pages/my-orders.html", auth: true },
            { key: "sales", label: "Sales", href: "/pages/my-sales.html", auth: true },
            { key: "messages", label: "Messages", href: "/pages/chat.html", auth: true }
        ];

        const visibleNavItems = navItems.filter((item) => !item.auth || isAuthenticated);
        const navLinks = visibleNavItems.map((item) => `
            <li><a class="nav-link ${activeKey === item.key ? "is-active" : ""}" href="${item.href}">${item.label}</a></li>
        `).join("");

        const authActions = isAuthenticated
            ? `
                <a href="/pages/profile.html" class="nav-profile-chip" title="View Profile">
                    <span class="nav-avatar-mini" id="navUserAvatar">P</span>
                    <span>Profile</span>
                </a>
                <button class="btn btn-secondary btn-sm" type="button" onclick="Auth.logout()">Logout</button>
            `
            : `
                <a href="/pages/login.html" class="btn btn-secondary btn-sm">Login</a>
                <a href="/pages/register.html" class="btn btn-primary btn-sm">Register</a>
            `;

        const searchMarkup = !isAuthPage ? `
            <form class="nav-search" onsubmit="return UI.handleHeaderSearch(event)">
                <div class="search-input-wrap">
                    <span class="search-icon">⌕</span>
                    <input class="search-input" name="q" type="search" placeholder="Search products..." />
                </div>
            </form>
        ` : "";

        header.innerHTML = `
            <nav class="site-nav">
                <a class="brand" href="/">
                    <span class="brand-mark">SM</span>
                    <span>Student Marketplace</span>
                </a>
                <button class="mobile-menu-toggle" type="button" aria-expanded="false" aria-label="Toggle navigation" onclick="UI.toggleMobileMenu()">
                    <span></span>
                    <span></span>
                    <span></span>
                </button>
                <div class="nav-cluster">
                    ${searchMarkup}
                    <ul class="nav-links">${navLinks}</ul>
                    <div class="auth-buttons">${authActions}</div>
                </div>
            </nav>
        `;

        if (isAuthenticated) {
            UI.loadNavUserProfile();
        }
    },

    loadNavUserProfile: async () => {
        try {
            const user = await API.get("/users/profile");
            const avatar = document.getElementById("navUserAvatar");
            if (avatar) {
                if (user.profilePictureUrl) {
                    avatar.style.backgroundImage = `url('${user.profilePictureUrl}')`;
                    avatar.textContent = "";
                } else {
                    avatar.style.backgroundImage = "none";
                    avatar.textContent = user.firstName ? user.firstName.charAt(0).toUpperCase() : "U";
                }
            }
        } catch (e) {
            // Silently swallow error if token expired or profile fetch failed
        }
    },

    toggleMobileMenu: () => {
        const button = document.querySelector(".mobile-menu-toggle");
        const expanded = button?.getAttribute("aria-expanded") === "true";
        document.body.classList.toggle("nav-open", !expanded);
        if (button) {
            button.setAttribute("aria-expanded", String(!expanded));
        }
    },

    closeMobileMenu: () => {
        document.body.classList.remove("nav-open");
        const button = document.querySelector(".mobile-menu-toggle");
        if (button) {
            button.setAttribute("aria-expanded", "false");
        }
    },

    handleHeaderSearch: (event) => {
        event.preventDefault();
        const query = new FormData(event.target).get("q");
        const text = String(query || "").trim();
        if (!text) {
            return false;
        }
        window.location.href = `/?q=${encodeURIComponent(text)}`;
        return false;
    },

    createPasswordToggle: (inputId) => {
        const input = document.getElementById(inputId);
        if (!input || input.dataset.toggleReady === "true") return;

        const wrapper = input.parentElement;
        if (!wrapper) return;
        wrapper.classList.add("password-field");

        const toggle = document.createElement("button");
        toggle.type = "button";
        toggle.className = "password-toggle";
        toggle.textContent = "Show";
        toggle.addEventListener("click", () => {
            const isPassword = input.type === "password";
            input.type = isPassword ? "text" : "password";
            toggle.textContent = isPassword ? "Hide" : "Show";
        });
        wrapper.appendChild(toggle);
        input.dataset.toggleReady = "true";
    },

    getValidImageUrls: (imageUrls) => {
        if (!Array.isArray(imageUrls)) {
            return [];
        }

        const unique = [];
        const seen = new Set();

        imageUrls.forEach((imageUrl) => {
            if (typeof imageUrl !== "string") {
                return;
            }

            const normalized = imageUrl.trim();
            if (!normalized || seen.has(normalized)) {
                return;
            }

            seen.add(normalized);
            unique.push(normalized);
        });

        return unique;
    },

    getPrimaryImageUrl: (imageUrls, placeholder = "https://via.placeholder.com/640x480?text=No+Image") => {
        const [firstImage] = UI.getValidImageUrls(imageUrls);
        return firstImage || placeholder;
    }
};

const Auth = {
    login: async (email, password) => {
        const response = await API.post("/auth/login", { email, password });
        if (response.token) {
            TokenManager.setToken(response.token);
            TokenManager.setUserId(response.userId);
            UI.showAlert(response.message || "Login successful!", "success");
            UI.redirectTo("/");
        }
        return response;
    },

    register: async (userData) => {
        const response = await API.post("/auth/register", userData);
        if (response.token) {
            TokenManager.setToken(response.token);
            TokenManager.setUserId(response.userId);
            UI.showAlert(response.message || "Registration successful!", "success");
            UI.redirectTo("/");
        }
        return response;
    },

    logout: () => {
        TokenManager.clearToken();
        TokenManager.clearUserId();
        UI.redirectTo("/pages/login.html");
    }
};

document.addEventListener("DOMContentLoaded", () => {
    UI.renderHeader();
    UI.createPasswordToggle("password");
    UI.createPasswordToggle("confirmPassword");
    UI.createPasswordToggle("oldPassword");
    UI.createPasswordToggle("newPassword");
    UI.createPasswordToggle("confirmNewPassword");

    document.body.addEventListener("click", (event) => {
        const target = event.target;
        if (!(target instanceof HTMLElement)) return;
        if (target.closest(".nav-link") || target.closest(".btn")) {
            UI.closeMobileMenu();
        }
    });
});
