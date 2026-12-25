// Repeating rows, delete confirmation, and keeping typed text when the session has expired.
const rowsOf = (list) => [...list.children].filter((child) => child.matches("[data-row]"));

function pathOf(element) {
  const row = element.parentElement.closest("[data-row]");
  if (!row) return "";
  const list = row.parentElement;
  const outer = pathOf(list);
  return `${outer ? `${outer}.` : ""}${list.dataset.list}[${rowsOf(list).indexOf(row)}]`;
}

function renumber() {
  for (const field of document.querySelectorAll("[data-row] [data-name]")) {
    field.name = pathOf(field) + (field.dataset.name ? `.${field.dataset.name}` : "");
  }
  for (const list of document.querySelectorAll("[data-list]")) {
    rowsOf(list).forEach((row, index) => {
      const number = row.querySelector(":scope > h3 [data-number]");
      if (number) number.textContent = index + 1;
    });
  }
}

const picker = document.getElementById("photo-picker");

async function loadPhotos(page) {
  const results = picker.querySelector("[data-results]");
  const query = new URLSearchParams({ q: picker.querySelector("input").value, page });
  try {
    const response = await fetch(`/cms/media/picker?${query}`, { redirect: "manual" });
    if (!response.ok) throw new Error("signed out");
    results.innerHTML = await response.text(); // our own page, escaped by the server
  } catch {
    results.textContent = "Không tải được ảnh. Kiểm tra mạng hoặc đăng nhập lại ở tab khác rồi thử lại.";
  }
}
picker?.querySelector("input").addEventListener("change", () => loadPhotos(0));

document.addEventListener("change", (event) => {
  const { files, dataset } = event.target;
  if (!files || !dataset.max) return;
  const tooBig = files[0]?.size > Number(dataset.max);
  event.target.setCustomValidity(tooBig ? `File quá nặng, tối đa ${Math.floor(dataset.max / 1048576)} MB.` : "");
  event.target.reportValidity();
});

const filled = (row) =>
  [...row.querySelectorAll("input, textarea, select")].some((f) => (f.type === "checkbox" ? f.checked : f.value.trim() !== ""));

document.addEventListener("click", (event) => {
  const button = event.target.closest("[data-act]");
  if (!button) return;
  const row = button.closest("[data-row]");
  switch (button.dataset.act) {
    case "add": {
      const template = button.previousElementSibling;
      const list = template.previousElementSibling;
      list.append(template.content.cloneNode(true));
      renumber();
      rowsOf(list).at(-1).querySelector("input, select, textarea").focus();
      return;
    }
    case "pick":
      picker.dataset.field = button.closest("[data-row]").querySelector("[data-name=mediaId]").name;
      picker.showModal();
      loadPhotos(0);
      return;
    case "close":
      picker.close();
      return;
    case "choose": {
      const field = document.getElementsByName(picker.dataset.field)[0];
      field.value = button.dataset.id;
      const image = field.nextElementSibling;
      image.src = button.querySelector("img").src;
      image.hidden = false;
      dirty = true;
      picker.close();
      return;
    }
    case "page":
      loadPhotos(button.dataset.page);
      return;
    case "up":
      if (row.previousElementSibling) row.previousElementSibling.before(row);
      break;
    case "down":
      if (row.nextElementSibling) row.nextElementSibling.after(row);
      break;
    case "remove": {
      const stops = [...row.querySelectorAll('[data-list="stops"] > [data-row]')].filter(filled).length;
      const question = stops ? `Bỏ ngày này sẽ mất ${stops} điểm dừng. Tiếp tục?` : "Bỏ mục này?";
      if (filled(row) && !confirm(question)) return;
      row.remove();
      renumber();
      return;
    }
  }
  renumber();
  button.focus();
});

document.addEventListener("submit", (event) => {
  const question = event.target.dataset.confirm;
  if (question && !confirm(question)) event.preventDefault();
});

const form = document.getElementById("content-form");
let dirty = false;
form?.addEventListener("input", () => (dirty = true));
window.addEventListener("beforeunload", (event) => {
  if (dirty) event.preventDefault();
});
form?.addEventListener("submit", async (event) => {
  event.preventDefault();
  renumber();
  const lost = document.getElementById("session-lost");
  try {
    const response = await fetch("/cms/session", { redirect: "manual", cache: "no-store" });
    if (!response.ok) throw new Error("signed out");
    form.elements._csrf.value = (await response.json()).csrf;
  } catch {
    lost.hidden = false;
    lost.scrollIntoView();
    return;
  }
  dirty = false;
  form.submit();
});
renumber();
