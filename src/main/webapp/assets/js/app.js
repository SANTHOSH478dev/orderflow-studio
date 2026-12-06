(function () {
    "use strict";

    // Client-side Bootstrap validation helper
    document.querySelectorAll(".needs-validation").forEach(function (form) {
        form.addEventListener("submit", function (event) {
            if (!form.checkValidity()) {
                event.preventDefault();
                event.stopPropagation();
            }
            form.classList.add("was-validated");
        });
    });

    // Confirmation prompt for destructive cancel forms (no inline onclick needed)
    document.querySelectorAll("form[data-confirm]").forEach(function (form) {
        form.addEventListener("submit", function (event) {
            var message = form.getAttribute("data-confirm");
            if (message && !window.confirm(message)) {
                event.preventDefault();
            }
        });
    });

    // Render Order Status Chart on dashboard.jsp if canvas is present
    var chartCanvas = document.getElementById("orderStatusChart");
    if (chartCanvas && typeof window.Chart === "function") {
        var counts = [
            Number(chartCanvas.dataset.created || 0),
            Number(chartCanvas.dataset.processing || 0),
            Number(chartCanvas.dataset.shipped || 0),
            Number(chartCanvas.dataset.delivered || 0),
            Number(chartCanvas.dataset.cancelled || 0)
        ];

        new window.Chart(chartCanvas, {
            type: "bar",
            data: {
                labels: ["CREATED", "PROCESSING", "SHIPPED", "DELIVERED", "CANCELLED"],
                datasets: [{
                    label: "Orders",
                    data: counts,
                    backgroundColor: [
                        "#3b82f6",
                        "#f59e0b",
                        "#6366f1",
                        "#10b981",
                        "#ef4444"
                    ],
                    borderRadius: 6
                }]
            },
            options: {
                responsive: true,
                plugins: {
                    legend: { display: false }
                },
                scales: {
                    y: {
                        beginAtZero: true,
                        ticks: { precision: 0 }
                    }
                }
            }
        });
    }

    // Azure Monitor Demo Triggers (only present when DEMO_MODE=true and user is ADMIN)
    var demoPanel = document.getElementById("azureDemoPanel");
    if (demoPanel) {
        var csrfMeta = document.querySelector('meta[name="csrf-token"]');
        var csrfToken = csrfMeta ? csrfMeta.getAttribute("content") : "";
        var outputBox = document.getElementById("demoResultOutput");

        demoPanel.querySelectorAll("button[data-demo-url]").forEach(function (btn) {
            btn.addEventListener("click", function () {
                var url = btn.getAttribute("data-demo-url");
                var method = btn.getAttribute("data-demo-method") || "GET";
                if (outputBox) {
                    outputBox.textContent = "Running " + method + " " + url + "...";
                }
                fetch(url, {
                    method: method,
                    headers: {
                        "Content-Type": "application/json",
                        "X-CSRF-Token": csrfToken
                    }
                })
                    .then(function (resp) {
                        return resp.text().then(function (text) {
                            return { status: resp.status, body: text };
                        });
                    })
                    .then(function (res) {
                        if (outputBox) {
                            outputBox.textContent = "HTTP " + res.status + "\n" + res.body;
                        }
                    })
                    .catch(function (err) {
                        if (outputBox) {
                            outputBox.textContent = "Request failed: " + err.message;
                        }
                    });
            });
        });
    }
})();
