function setupCheckout(page, cart) {
    const rows = [...page.querySelectorAll(".order-item")];
    const buy = page.querySelector("#buy");
    const notice = page.querySelector("#payment-message");
    const params = new URLSearchParams(location.search);
    const sessionId = params.get("session_id");
    let busy = Boolean(sessionId);
    let lines = [];

    function message(text) {
        notice.hidden = false;
        notice.textContent = text;
    }

    function update() {
        let total = 0;
        lines = [];
        for (const row of rows) {
            const item = cart.items.find(entry => entry.name === row.querySelector("h3").textContent);
            row.hidden = !item;
            if (!item) continue;
            const amount = Number(row.dataset.price) * item.quantity;
            lines.push({ id: Number(row.dataset.id), quantity: item.quantity });
            total += amount;
            row.querySelector("strong").textContent = amount + " kr.";
            row.querySelector("output").value = item.quantity;
            const [minus, plus, remove] = row.querySelectorAll("button");
            minus.disabled = busy || item.quantity <= 1;
            plus.disabled = busy || item.quantity >= 99;
            remove.disabled = busy;
            minus.onclick = () => cart.change(item, item.quantity - 1);
            plus.onclick = () => cart.change(item, item.quantity + 1);
            remove.onclick = () => cart.change(item, 0);
        }
        page.querySelector(".order-total strong").textContent = total + " kr.";
        page.querySelector("#empty-cart").hidden = lines.length > 0;
        buy.disabled = busy || !lines.length;
    }

    buy.onclick = async () => {
        busy = true;
        update();
        buy.textContent = "Åbner Stripe …";
        try {
            const response = await fetch(page.dataset.session, {
                method: "POST",
                headers: { "Content-Type": "application/json", "X-CSRF-TOKEN": document.querySelector('meta[name="csrf"]').content },
                body: JSON.stringify(lines)
            });
            if (!response.ok) throw new Error();
            const { url, id } = await response.json();
            sessionStorage.setItem("stylezone.pending", JSON.stringify({ id, lines }));
            location.assign(url);
        } catch {
            busy = false;
            update();
            buy.textContent = "Køb nu";
            message("Betalingen kunne ikke åbnes. Din kurv er gemt. Prøv igen senere.");
            notice.scrollIntoView({ block: "center" });
        }
    };

    async function checkStatus(attempt = 0) {
        message("Vi venter på bekræftelse fra Stripe. Du skal ikke betale igen.");
        try {
            const response = await fetch(page.dataset.status + "?id=" + encodeURIComponent(sessionId));
            if (!response.ok) throw new Error();
            const { status: state, number } = await response.json();
            if (state === "pending") {
                if (attempt < 12) setTimeout(() => checkStatus(attempt + 1), 2500);
                return;
            }
            if (state === "paid") {
                if (sessionStorage.getItem("stylezone.pending") === JSON.stringify({ id: sessionId, lines })) {
                    sessionStorage.removeItem("stylezone.pending");
                    cart.clear();
                }
                location.replace(page.dataset.orders + number);
            } else if (state === "failed") {
                message("Betalingen blev ikke gennemført. Du kan prøve igen.");
                busy = false;
                update();
            }
        } catch {
            message("Vi kunne ikke bekræfte betalingen. Kontakt salonen, før du prøver igen.");
        }
    }

    if (params.has("cancelled")) message("Betalingen blev afbrudt. Dine varer er stadig i kurven.");
    if (sessionId) checkStatus();
    return update;
}
