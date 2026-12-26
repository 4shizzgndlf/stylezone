const gallery = document.querySelector(".gallery");
const enlarged = gallery.querySelector("dialog");
const thumbnails = gallery.querySelectorAll(".thumbnails button");
const mainPhoto = gallery.querySelector(".gallery-main");

function selectPhoto(index) {
    thumbnails.forEach((button, i) => button.setAttribute("aria-pressed", String(i === index)));
    gallery.querySelectorAll(".gallery-main .packshot, dialog .packshot").forEach(photo => {
        photo.classList.toggle("lifestyle", index === 1);
    });
}

thumbnails.forEach((button, i) => button.onclick = () => selectPhoto(i));
mainPhoto.onclick = () => enlarged.showModal();
enlarged.onclick = () => enlarged.close();
gallery.onkeydown = event => {
    if (event.key === "ArrowRight" || event.key === "ArrowLeft") {
        selectPhoto(thumbnails[0].getAttribute("aria-pressed") === "true" ? 1 : 0);
    }
};
