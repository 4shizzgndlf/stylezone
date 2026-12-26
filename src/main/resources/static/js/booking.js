const booking = document.querySelector("#booking");
if (booking) {
    const form = booking.querySelector("form");
    const treatment = form.querySelector("select");
    const submit = form.querySelector('[type="submit"]');
    const [previous, next] = form.querySelectorAll(".week-nav button");
    const days = form.querySelector(".days");
    const slots = form.querySelector(".slots");
    const status = form.querySelector('[role="status"]');
    const retry = form.querySelector(".retry");
    const key = "stylezone.booking";
    let calendar = [];
    let index = 0;
    let selected = "";

    function dateLabel(i, options) {
        return new Date(calendar[i].date + "T12:00").toLocaleDateString("da-DK", options);
    }

    function summary() {
        const label = dateLabel(index, { weekday: "long", day: "numeric", month: "long" });
        form.querySelector("output").textContent = selected ? label + " kl. " + selected : "Vælg en ledig tid";
        if (submit) submit.disabled = !selected;
    }

    function render() {
        const first = index - index % 7;
        previous.disabled = first === 0;
        next.disabled = first + 7 >= calendar.length;
        const short = { day: "numeric", month: "short" };
        form.querySelector(".week-nav strong").textContent = dateLabel(first, short) + " – " + dateLabel(first + 6, short);
        days.replaceChildren();
        for (let i = first; i < first + 7; i++) {
            const button = document.createElement("button");
            button.type = "button";
            button.textContent = dateLabel(i, { weekday: "short" }).replace(".", "");
            const number = document.createElement("strong");
            number.textContent = Number(calendar[i].date.slice(-2));
            button.append(number);
            button.disabled = !calendar[i].times.length;
            button.setAttribute("aria-pressed", String(i === index));
            button.setAttribute("aria-label", dateLabel(i, { dateStyle: "full" }));
            button.onclick = () => {
                index = i;
                selected = "";
                render();
                days.children[i - first].focus({ preventScroll: true });
            };
            days.append(button);
        }
        slots.replaceChildren();
        const day = calendar[index];
        status.textContent = day.times.length ? "" : "Ingen ledige tider i denne uge.";
        for (const time of day.times) {
            const label = document.createElement("label");
            const radio = document.createElement("input");
            radio.type = "radio";
            radio.name = "start";
            radio.value = day.date + "T" + time;
            radio.required = true;
            radio.checked = selected === time;
            radio.onchange = () => {
                selected = time;
                summary();
            };
            label.append(radio, time);
            slots.append(label);
        }
        summary();
    }

    function week(offset) {
        const first = index - index % 7 + offset;
        const available = calendar.slice(first, first + 7).findIndex(day => day.times.length);
        index = first + Math.max(0, available);
        selected = "";
        render();
    }

    async function loadCalendar() {
        retry.hidden = true;
        status.textContent = "Henter ledige tider …";
        try {
            const response = await fetch(booking.dataset.times, { cache: "no-store" });
            if (!response.ok) throw new Error();
            calendar = await response.json();
        } catch {
            status.textContent = "Vi kunne ikke hente tiderne.";
            retry.hidden = false;
            return;
        }
        let saved;
        try {
            saved = JSON.parse(sessionStorage.getItem(key));
            sessionStorage.removeItem(key);
        } catch { /* Storage is optional. */ }
        if (saved) treatment.value = saved.beard;
        const wanted = calendar.findIndex(day => day.date === saved?.date && day.times.length);
        index = wanted >= 0 ? wanted : Math.max(0, calendar.findIndex(day => day.times.length));
        selected = calendar[index].times.includes(saved?.time) ? saved.time : "";
        render();
    }

    previous.onclick = () => week(-7);
    next.onclick = () => week(7);
    retry.onclick = loadCalendar;
    form.querySelectorAll("a").forEach(link => link.addEventListener("click", () => {
        if (!calendar[index]) return;
        try {
            sessionStorage.setItem(key, JSON.stringify({
                date: calendar[index].date, time: selected, beard: treatment.value
            }));
        } catch { /* Login still works without storage. */ }
    }));
    window.addEventListener("pageshow", event => {
        if (event.persisted) loadCalendar();
    });
    loadCalendar();
}
