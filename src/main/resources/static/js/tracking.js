(() => {
    "use strict";

    const modal = document.getElementById("login-modal");
    const openButtons = document.querySelectorAll("[data-open-login]");
    const closeButtons = document.querySelectorAll("[data-close-login]");
    const usernameInput = document.getElementById("login-username");
    const passwordInput = document.getElementById("login-password");
    const passwordToggle = document.querySelector("[data-toggle-password]");
    const loginForm = modal?.querySelector(".login-form");
    const loginSubmit = loginForm?.querySelector(".login-submit");
    const loginLocked = modal?.querySelector(".login-locked");
    const loginCountdown = document.getElementById("login-retry-countdown");
    const trackingForm = document.querySelector(".tracking-form");
    const trackingInput = document.getElementById("tracking-code");
    const trackButton = trackingForm?.querySelector(".track-button");
    const progressPanel = document.getElementById("verification-progress");
    const progressList = document.getElementById("verification-steps");
    const progressMessage = document.getElementById("verification-message");
    const retryPanel = document.getElementById("tracking-retry");
    const retryCountdown = document.getElementById("retry-countdown");
    let previousFocus = null;
    let retryInterval = null;
    let loginRetryInterval = null;

    const verificationSteps = [
        { title: "Analyst in process", description: "Connecting to secure routine core." },
        { title: "Searching transaction index database", description: "Locating the submitted reference." },
        { title: "Checking transaction reference integrity", description: "Reviewing reference format and availability." },
        { title: "Reviewing compliance sequence", description: "Preparing the demonstration verification summary." },
        { title: "Preparing tracking details", description: "Finalizing the tracking presentation." }
    ];

    const wait = (milliseconds) => new Promise((resolve) => window.setTimeout(resolve, milliseconds));

    const startLoginCountdown = () => {
        if (!loginLocked || !loginCountdown || !loginForm) return;
        let remaining = Number(loginCountdown.textContent.trim());
        if (!Number.isFinite(remaining) || remaining <= 0) return;

        const setLoginAvailability = (disabled) => {
            if (loginSubmit) loginSubmit.disabled = disabled;
            if (usernameInput) usernameInput.disabled = disabled;
            if (passwordInput) passwordInput.disabled = disabled;
            if (passwordToggle) passwordToggle.disabled = disabled;
        };

        setLoginAvailability(true);
        window.clearInterval(loginRetryInterval);

        const tick = () => {
            loginCountdown.textContent = String(Math.max(0, remaining));
            if (remaining <= 0) {
                window.clearInterval(loginRetryInterval);
                setLoginAvailability(false);
                loginLocked.hidden = true;
                return;
            }
            remaining -= 1;
        };

        tick();
        loginRetryInterval = window.setInterval(tick, 1000);
    };

    const openModal = () => {
        if (!modal || modal.classList.contains("is-open")) return;
        previousFocus = document.activeElement;
        modal.classList.add("is-open");
        modal.setAttribute("aria-hidden", "false");
        document.body.classList.add("modal-open");
        window.setTimeout(() => usernameInput?.focus(), 120);
    };

    const closeModal = () => {
        if (!modal || !modal.classList.contains("is-open")) return;
        modal.classList.remove("is-open");
        modal.setAttribute("aria-hidden", "true");
        document.body.classList.remove("modal-open");
        previousFocus?.focus();
    };

    openButtons.forEach((button) => button.addEventListener("click", openModal));
    closeButtons.forEach((button) => button.addEventListener("click", closeModal));

    modal?.addEventListener("click", (event) => {
        if (event.target === modal) closeModal();
    });

    document.addEventListener("keydown", (event) => {
        const shortcut = (event.ctrlKey || event.metaKey) && event.shiftKey
            && event.key.toLowerCase() === "k";
        if (shortcut) {
            event.preventDefault();
            modal?.classList.contains("is-open") ? closeModal() : openModal();
        } else if (event.key === "Escape" && modal?.classList.contains("is-open")) {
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

    const showRetry = (seconds) => {
        if (!retryPanel || !retryCountdown) return;
        window.clearInterval(retryInterval);
        let remaining = seconds;
        retryPanel.hidden = false;
        retryCountdown.textContent = String(remaining);
        if (trackButton) trackButton.disabled = true;
        retryInterval = window.setInterval(() => {
            remaining -= 1;
            retryCountdown.textContent = String(Math.max(0, remaining));
            if (remaining <= 0) {
                window.clearInterval(retryInterval);
                retryPanel.hidden = true;
                if (trackButton) trackButton.disabled = false;
            }
        }, 1000);
    };

    const renderSteps = () => {
        progressList.replaceChildren();
        verificationSteps.forEach((step, index) => {
            const item = document.createElement("li");
            item.className = "verification-step";
            item.innerHTML = '<span class="step-indicator" aria-hidden="true"></span>'
                + '<div class="step-copy"><strong></strong><span></span></div>';
            item.querySelector("strong").textContent = step.title;
            item.querySelector(".step-copy span").textContent = step.description;
            item.dataset.index = String(index);
            progressList.append(item);
        });
    };

    const runVerification = async () => {
        const code = trackingInput.value.trim().toUpperCase();
        if (!/^TRN-\d{14}-\d{6}$/.test(code)) {
            progressMessage.textContent = "Enter a reference in the format TRN-YYYYMMDDHHMMSS-XXXXXX.";
            progressMessage.hidden = false;
            trackingInput.focus();
            return;
        }

        progressMessage.hidden = true;
        retryPanel.hidden = true;
        progressPanel.hidden = false;
        progressPanel.setAttribute("aria-busy", "true");
        trackButton.disabled = true;
        trackingInput.disabled = true;
        renderSteps();

        const items = [...progressList.children];
        const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
        for (let index = 0; index < items.length; index += 1) {
            const item = items[index];
            item.classList.add("is-active");
            await wait(reducedMotion ? 100 : (index === items.length - 1 ? 4000 : 2000));
            item.classList.remove("is-active");
            item.classList.add("is-complete");
        }

        try {
            const response = await fetch("/tracking/verify?code=" + encodeURIComponent(code), {
                method: "GET",
                headers: { "Accept": "application/json" },
                cache: "no-store"
            });
            if (response.status === 204) {
                window.location.assign("/tracking/result?code=" + encodeURIComponent(code));
                return;
            }
            if (response.status === 429) {
                const seconds = Number(response.headers.get("Retry-After")) || 30;
                progressMessage.textContent = "Too many unsuccessful attempts. Please wait before trying again.";
                progressMessage.hidden = false;
                showRetry(seconds);
            } else if (response.status === 404) {
                progressMessage.textContent = "We couldn't find an operation with this tracking number. Check the reference and try again.";
                progressMessage.hidden = false;
            } else {
                progressMessage.textContent = "The tracking service is temporarily unavailable. Please try again.";
                progressMessage.hidden = false;
            }
        } catch (error) {
            progressMessage.textContent = "Unable to reach the tracking service. Check your connection and try again.";
            progressMessage.hidden = false;
        } finally {
            progressPanel.setAttribute("aria-busy", "false");
            trackingInput.disabled = false;
            if (!retryPanel || retryPanel.hidden) trackButton.disabled = false;
        }
    };

    trackingForm?.addEventListener("submit", (event) => {
        event.preventDefault();
        runVerification();
    });

    startLoginCountdown();
    if (modal?.querySelector(".login-error, .login-logout")) openModal();
})();
