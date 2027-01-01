(() => {
    "use strict";

    const modal = document.getElementById("login-modal");
    const openButtons = document.querySelectorAll("[data-open-login]");
    const closeButtons = document.querySelectorAll("[data-close-login]");
    const passwordInput = document.getElementById("login-password");
    const passwordToggle = document.querySelector("[data-toggle-password]");
    const usernameInput = document.getElementById("login-username");
    let previousFocus = null;

    if (!modal) return;

    const openModal = () => {
        previousFocus = document.activeElement;
        modal.classList.add("is-open");
        modal.setAttribute("aria-hidden", "false");
        document.body.classList.add("modal-open");
        window.setTimeout(() => usernameInput?.focus(), 80);
    };

    const closeModal = () => {
        modal.classList.remove("is-open");
        modal.setAttribute("aria-hidden", "true");
        document.body.classList.remove("modal-open");
        previousFocus?.focus();
    };

    openButtons.forEach((button) => button.addEventListener("click", openModal));
    closeButtons.forEach((button) => button.addEventListener("click", closeModal));

    modal.addEventListener("click", (event) => {
        if (event.target === modal) closeModal();
    });

    document.addEventListener("keydown", (event) => {
        const isShortcut = (event.ctrlKey || event.metaKey)
            && event.shiftKey
            && event.key.toLowerCase() === "k";

        if (isShortcut) {
            event.preventDefault();
            if (modal.classList.contains("is-open")) closeModal();
            else openModal();
        }

        if (event.key === "Escape" && modal.classList.contains("is-open")) {
            closeModal();
        }
    });

    passwordToggle?.addEventListener("click", () => {
        const isPassword = passwordInput.type === "password";
        passwordInput.type = isPassword ? "text" : "password";
        passwordToggle.textContent = isPassword ? "Hide" : "Show";
        passwordToggle.setAttribute("aria-label", isPassword ? "Hide password" : "Show password");
        passwordToggle.setAttribute("aria-pressed", String(isPassword));
    });

    // Reopen the dialog when Spring Security returns a login error or logout notice.
    if (modal.querySelector(".login-error, .login-logout")) {
        openModal();
    }
})();