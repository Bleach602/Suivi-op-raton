(() => {
    "use strict";

    const modal = document.getElementById("login-modal");
    if (!modal) return;

    const openButtons = document.querySelectorAll("[data-open-login]");
    const closeButtons = document.querySelectorAll("[data-close-login]");
    const usernameInput = document.getElementById("login-username");
    const passwordInput = document.getElementById("login-password");
    const passwordToggle = document.querySelector("[data-toggle-password]");
    let previousFocus = null;

    const openModal = () => {
        if (modal.classList.contains("is-open")) return;
        previousFocus = document.activeElement;
        modal.classList.add("is-open");
        modal.setAttribute("aria-hidden", "false");
        document.body.classList.add("modal-open");
        window.setTimeout(() => usernameInput?.focus(), 120);
    };

    const closeModal = () => {
        if (!modal.classList.contains("is-open")) return;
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
        const shortcut = (event.ctrlKey || event.metaKey) && event.shiftKey
            && event.key.toLowerCase() === "k";

        if (shortcut) {
            event.preventDefault();
            modal.classList.contains("is-open") ? closeModal() : openModal();
        } else if (event.key === "Escape" && modal.classList.contains("is-open")) {
            closeModal();
        }
    });

    passwordToggle?.addEventListener("click", () => {
        const reveal = passwordInput.type === "password";
        passwordInput.type = reveal ? "text" : "password";
        passwordToggle.setAttribute("aria-pressed", String(reveal));
        passwordToggle.setAttribute("aria-label", reveal ? "Hide password" : "Show password");
        passwordInput.focus({ preventScroll: true });
    });

    if (modal.querySelector(".login-error, .login-logout")) openModal();
})();