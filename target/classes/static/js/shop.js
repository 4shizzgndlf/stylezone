const grid = document.querySelector(".shop-grid");
const search = document.querySelector(".shop-search input");
const sort = document.querySelector(".shop-tools select");
const categories = document.querySelectorAll(".categories button");
const reset = document.querySelector("#clear-filters");
const cards = Array.from(grid.children, tile => ({
    tile,
    name: tile.querySelector("strong").textContent,
    price: parseInt(tile.querySelector(".product").lastElementChild.textContent, 10),
    category: tile.dataset.category,
    description: tile.querySelector(".product").dataset.description
}));
const collator = new Intl.Collator("da");
const order = {
    low: (a, b) => a.price - b.price,
    high: (a, b) => b.price - a.price,
    az: (a, b) => collator.compare(a.name, b.name),
    za: (a, b) => collator.compare(b.name, a.name)
};
const params = new URLSearchParams(location.search);
let category = params.get("kategori") || "";
if (![...categories].some(button => button.value === category)) category = "";
search.value = params.get("q") || "";
sort.value = Object.hasOwn(order, params.get("sort")) ? params.get("sort") : "default";

function updateShop() {
    const query = search.value.trim().toLocaleLowerCase("da");
    categories.forEach(button => button.setAttribute("aria-pressed", String(button.value === category)));
    const sorted = sort.value === "default" ? cards : [...cards].sort(order[sort.value]);
    let count = 0;
    for (const card of sorted) {
        const text = [card.name, card.category, card.description].join(" ").toLocaleLowerCase("da");
        card.tile.hidden = Boolean(category && category !== card.category) || !text.includes(query);
        if (!card.tile.hidden) count++;
    }
    grid.replaceChildren(...sorted.map(card => card.tile));
    document.querySelector(".shop-results span").textContent = count + (count === 1 ? " produkt" : " produkter");
    document.querySelector(".empty-shop").hidden = count !== 0;
    reset.hidden = !category && !query && sort.value === "default";

    const url = new URL(location.href);
    for (const [key, value] of Object.entries({ kategori: category, q: search.value.trim(), sort: sort.value === "default" ? "" : sort.value })) {
        if (value) url.searchParams.set(key, value);
        else url.searchParams.delete(key);
    }
    history.replaceState(null, "", url);
}

categories.forEach(button => button.onclick = () => {
    category = button.value;
    updateShop();
});
search.oninput = updateShop;
sort.onchange = updateShop;
reset.onclick = () => {
    category = search.value = "";
    sort.value = "default";
    updateShop();
    search.focus();
};
updateShop();
