const hamburger = document.getElementById("hamburger");
const mobileMenu = document.getElementById("mobileMenu");

hamburger.addEventListener("click", () => {
    hamburger.classList.toggle("active");
    mobileMenu.classList.toggle("active");
});
mobileMenu.addEventListener("click", event => {
    if (event.target.closest("a")) {
        hamburger.classList.remove("active");
        mobileMenu.classList.remove("active");
    }
});

document.querySelectorAll(".cancel-booking").forEach(form => {
    form.addEventListener("submit", event => {
        if (!window.confirm(form.dataset.confirm)) event.preventDefault();
    });
});

const adminBadge = document.querySelector("[data-count-url]");
if (adminBadge) {
    const orders = document.querySelector("#all-orders");
    const refresh = document.querySelector("#refresh-orders");
    const pending = new Set();
    let updating = false;

    async function updateOrders() {
        if (updating || document.hidden) return;
        updating = true;
        const viewed = [...pending];
        try {
            const response = viewed.length
                ? await fetch(orders.dataset.viewed, {
                    method: "POST",
                    headers: { "Content-Type": "application/json", "X-CSRF-TOKEN": orders.dataset.token },
                    body: JSON.stringify(viewed)
                })
                : await fetch(adminBadge.dataset.countUrl, { cache: "no-store" });
            if (!response.ok || response.redirected) return;
            const count = await response.json();
            viewed.forEach(number => {
                pending.delete(number);
                orders.querySelector('[data-unread="' + number + '"]')?.removeAttribute("data-unread");
            });
            document.querySelectorAll(".order-badge").forEach(badge => {
                badge.textContent = count;
                badge.hidden = count === 0;
                badge.parentElement.setAttribute("aria-label", count ? "Min konto, nye ordrer: " + count : "Min konto");
            });
            if (refresh) refresh.hidden = count <= orders.querySelectorAll("[data-unread]").length;
        } catch {
            // Retry on the next poll if the connection drops.
        } finally {
            updating = false;
            if ([...pending].some(id => !viewed.includes(id))) updateOrders();
        }
    }

    if (orders) {
        refresh.onclick = event => {
            event.preventDefault();
            location.reload();
        };
        const observer = new IntersectionObserver(entries => {
            for (const entry of entries) {
                if (!entry.isIntersecting || entry.intersectionRatio < 0.6) continue;
                pending.add(Number(entry.target.parentElement.dataset.unread));
                observer.unobserve(entry.target);
            }
            if (pending.size) updateOrders();
        }, { threshold: 0.6, rootMargin: "-92px 0px 0px" });
        orders.querySelectorAll("[data-unread] summary").forEach(row => observer.observe(row));
    }
    updateOrders();
    setInterval(updateOrders, 15000);
    document.addEventListener("visibilitychange", updateOrders);
}

const salon = document.querySelector(".salon");
if (salon) {
    const navbar = document.querySelector(".navbar");
    const updateNavbar = () => navbar.classList.toggle("scrolled", window.scrollY > 0);
    updateNavbar();
    window.addEventListener("scroll", updateNavbar, { passive: true });

    const scenes = salon.querySelectorAll(".scene");
    const controls = salon.querySelector(".scene-controls");
    const [front, inside, toggle] = controls.querySelectorAll("button");
    let active = 0;
    let paused = matchMedia("(prefers-reduced-motion: reduce)").matches;
    let timer;

    function showScene(index) {
        clearTimeout(timer);
        if (index !== active) scenes[index].currentTime = 0;
        active = index;
        scenes.forEach((video, i) => {
            const visible = i === active;
            video.classList.toggle("current", visible);
            video.setAttribute("aria-hidden", String(!visible));
            controls.children[i].setAttribute("aria-pressed", String(visible));
            if (visible && !paused && !document.hidden) {
                video.play().catch(() => {}); // Posters remain usable without autoplay.
            } else {
                video.pause();
            }
        });
        toggle.textContent = paused ? "▶" : "Ⅱ";
        toggle.setAttribute("aria-label", paused ? "Afspil" : "Sæt på pause");
        if (!paused && !document.hidden) {
            timer = setTimeout(() => showScene(1 - active), 7000 - scenes[active].currentTime * 1000);
        }
    }

    front.onclick = () => showScene(0);
    inside.onclick = () => showScene(1);
    toggle.onclick = () => {
        paused = !paused;
        showScene(active);
    };
    document.addEventListener("visibilitychange", () => showScene(active));
    controls.hidden = false;
    showScene(0);
}

const track = document.querySelector(".product-track");
if (track) {
    const products = track.closest(".products");
    const [back, counter, next] = products.querySelector(".product-controls").children;
    const pageCount = () => Math.round(track.scrollWidth / track.clientWidth);
    const currentPage = () => Math.round(track.scrollLeft / track.clientWidth);

    function updateCounter() {
        const label = (currentPage() + 1) + " / " + pageCount();
        if (counter.textContent !== label) counter.textContent = label;
    }

    function move(step) {
        const page = (currentPage() + step + pageCount()) % pageCount();
        track.scrollTo({
            left: page * track.clientWidth,
            behavior: matchMedia("(prefers-reduced-motion: reduce)").matches ? "instant" : "smooth"
        });
    }

    back.onclick = () => move(-1);
    next.onclick = () => move(1);
    track.addEventListener("scroll", updateCounter, { passive: true });
    new ResizeObserver(updateCounter).observe(track);
    updateCounter();

}

const cartDialog = document.querySelector(".cart-dialog");
if (cartDialog) {
    const key = "stylezone.cart";
    let items = [];
    try {
        items = JSON.parse(sessionStorage.getItem(key) || "[]");
    } catch {
        // Keep the cart usable when browser storage is disabled.
    }

    const checkoutPage = document.querySelector("#checkout");
    const refreshCheckout = checkoutPage && setupCheckout(checkoutPage, {
        get items() { return items; },
        change(item, quantity) {
            if (quantity === 0) items = items.filter(entry => entry !== item);
            else item.quantity = quantity;
            renderCart();
        },
        clear() {
            items = [];
            renderCart();
        }
    });

    function renderCart() {
        const list = cartDialog.querySelector(".cart-items");
        list.replaceChildren();
        let count = 0;
        let total = 0;
        for (const item of items) {
            count += item.quantity;
            total += item.price * item.quantity;
            const row = cartDialog.querySelector("template").content.firstElementChild.cloneNode(true);
            const photo = row.querySelector(".packshot");
            if (item.photo) photo.classList.add(item.photo);
            else photo.style.background = "#f1f4f7";
            row.querySelector("h3").textContent = item.name;
            row.querySelector("p").textContent = "Antal: " + item.quantity;
            row.querySelector("span").textContent = item.price * item.quantity + " kr.";
            const remove = row.querySelector("button");
            remove.setAttribute("aria-label", "Fjern " + item.name);
            remove.onclick = () => {
                items = items.filter(entry => entry !== item);
                renderCart();
            };
            list.append(row);
        }
        if (!count) list.textContent = "Din kurv er tom.";
        cartDialog.querySelector("h2 span").textContent = count;
        cartDialog.querySelector("footer strong").textContent = total + " kr.";
        document.querySelectorAll(".cart-count").forEach(badge => {
            badge.hidden = !count;
            badge.textContent = count;
        });
        try {
            sessionStorage.setItem(key, JSON.stringify(items));
        } catch {
            // In-memory cart only.
        }
        if (refreshCheckout) refreshCheckout();
    }

    cartDialog.addEventListener("click", event => {
        if (event.target === cartDialog && event.clientX < cartDialog.getBoundingClientRect().left) {
            cartDialog.close();
        }
    });
    document.querySelectorAll(".cart-open").forEach(button => {
        button.onclick = () => {
            if (mobileMenu.classList.contains("active")) {
                mobileMenu.classList.remove("active");
                hamburger.classList.remove("active");
                hamburger.focus({ preventScroll: true });
            }
            cartDialog.showModal();
        };
    });
    function addProduct(name, price, photo, quantity) {
        const item = items.find(entry => entry.name === name);
        if ((item?.quantity || 0) + quantity > 99) return false;
        if (item) item.quantity += quantity;
        else items.push({ name, price, photo, quantity });
        renderCart();
        return true;
    }

    const purchaseForm = document.querySelector("#product-form");
    if (purchaseForm) {
        const input = purchaseForm.elements.quantity;
        const price = Number(purchaseForm.dataset.price);
        const [minus, plus] = purchaseForm.querySelectorAll('button[type="button"]');
        const error = purchaseForm.querySelector('[role="alert"]');
        function updatePrice() {
            const quantity = input.valueAsNumber;
            minus.disabled = quantity <= 1;
            plus.disabled = quantity >= 99;
            purchaseForm.querySelector("output").textContent = input.validity.valid ? price * quantity + " kr." : "–";
            error.textContent = "";
        }
        minus.onclick = () => { input.stepDown(); updatePrice(); };
        plus.onclick = () => { input.stepUp(); updatePrice(); };
        input.oninput = updatePrice;
        updatePrice();
        purchaseForm.onsubmit = event => {
            event.preventDefault();
            if (!addProduct(purchaseForm.dataset.name, price, purchaseForm.dataset.photo, input.valueAsNumber)) {
                error.textContent = "Du kan højst have 99 af samme vare i kurven.";
                return;
            }
            input.value = 1;
            updatePrice();
            cartDialog.showModal();
        };
    }

    document.querySelectorAll(".add-cart").forEach(button => {
        const card = button.previousElementSibling;
        const name = card.querySelector("strong").textContent;
        const photo = card.querySelector(".packshot").classList[1];
        const existing = items.find(item => item.name === name);
        if (existing) existing.photo = photo;
        const price = parseInt(card.lastElementChild.textContent, 10);
        let reset;
        button.onclick = () => {
            button.textContent = addProduct(name, price, photo, 1) ? "Tilføjet ✓" : "Maks. 99 stk.";
            clearTimeout(reset);
            reset = setTimeout(() => button.textContent = "Tilføj til kurv", 1300);
        };
    });
    renderCart();
    window.addEventListener("pageshow", event => {
        if (event.persisted) location.reload();
    });
}
