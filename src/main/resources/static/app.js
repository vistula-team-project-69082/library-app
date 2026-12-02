// ===== Library App – frontend (calls the Java REST API with fetch) =====

const API = "/api/books";
let editingId = null;   // null = adding a new book, number = editing that book

const form = document.getElementById("book-form");
const titleInput = document.getElementById("book-title");
const authorInput = document.getElementById("book-author");
const yearInput = document.getElementById("book-year");
const submitBtn = document.getElementById("book-submit");
const cancelBtn = document.getElementById("cancel-edit");
const formTitle = document.getElementById("form-title");
const list = document.getElementById("book-list");
const statusMsg = document.getElementById("status-message");
const searchInput = document.getElementById("search");
const filterSelect = document.getElementById("filter");
const countText = document.getElementById("count");

function showMessage(text, isError = false) {
  statusMsg.textContent = text;
  statusMsg.className = isError ? "error" : "success";
}

// Sends a request and returns the JSON answer. Throws an Error with the server message for 4xx/5xx.
async function api(method, url, body) {
  const options = { method, headers: {} };
  if (body !== undefined) {
    options.headers["Content-Type"] = "application/json";
    options.body = JSON.stringify(body);
  }
  const response = await fetch(url, options);
  if (response.status === 204) return null;          // No Content (e.g. after DELETE)
  const data = await response.json().catch(() => null);
  if (!response.ok) {
    throw new Error(data && data.error ? data.error : "Request failed (" + response.status + ")");
  }
  return data;
}

// ---------- Load and show books ----------

async function loadBooks() {
  const params = new URLSearchParams();
  if (searchInput.value.trim()) params.set("search", searchInput.value.trim());
  if (filterSelect.value) params.set("available", filterSelect.value);
  try {
    const books = await api("GET", API + (params.toString() ? "?" + params : ""));
    renderBooks(books);
  } catch (err) {
    showMessage("Could not load books: " + err.message, true);
  }
}

function renderBooks(books) {
  list.innerHTML = "";
  books.forEach(book => {
    const tr = document.createElement("tr");

    [book.id, book.title, book.author, book.publishedYear ?? "–"].forEach(value => {
      const td = document.createElement("td");
      td.textContent = value;
      tr.appendChild(td);
    });

    const statusTd = document.createElement("td");
    const badge = document.createElement("span");
    badge.className = "badge " + (book.available ? "available" : "borrowed");
    badge.textContent = book.available ? "Available" : "Borrowed by " + book.borrowedBy;
    statusTd.appendChild(badge);
    tr.appendChild(statusTd);

    const actions = document.createElement("td");
    actions.appendChild(button("Edit", "edit", () => startEditing(book)));
    if (book.available) {
      actions.appendChild(button("Borrow", "borrow", () => borrowBook(book)));
    } else {
      actions.appendChild(button("Return", "return", () => returnBook(book)));
    }
    actions.appendChild(button("Delete", "delete", () => deleteBook(book)));
    tr.appendChild(actions);

    list.appendChild(tr);
  });
  countText.textContent = books.length + " book(s)";
}

function button(text, cls, onClick) {
  const b = document.createElement("button");
  b.textContent = text;
  b.className = "small " + cls;
  b.addEventListener("click", onClick);
  return b;
}

// ---------- Create / update ----------

form.addEventListener("submit", async (event) => {
  event.preventDefault();
  const book = {
    title: titleInput.value.trim(),
    author: authorInput.value.trim(),
    publishedYear: yearInput.value ? Number(yearInput.value) : null
  };
  try {
    if (editingId === null) {
      await api("POST", API, book);
      showMessage("Book added.");
    } else {
      await api("PUT", API + "/" + editingId, book);
      showMessage("Book updated.");
    }
    stopEditing();
    loadBooks();
  } catch (err) {
    showMessage(err.message, true);   // e.g. "title is required" from the server (400)
  }
});

function startEditing(book) {
  editingId = book.id;
  titleInput.value = book.title;
  authorInput.value = book.author;
  yearInput.value = book.publishedYear ?? "";
  formTitle.textContent = "Edit book #" + book.id;
  submitBtn.textContent = "Save Changes";
  cancelBtn.hidden = false;
  titleInput.focus();
}

function stopEditing() {
  editingId = null;
  form.reset();
  formTitle.textContent = "Add a new book";
  submitBtn.textContent = "Add Book";
  cancelBtn.hidden = true;
}
cancelBtn.addEventListener("click", stopEditing);

// ---------- Delete / borrow / return ----------

async function deleteBook(book) {
  if (!confirm('Delete "' + book.title + '"?')) return;
  try {
    await api("DELETE", API + "/" + book.id);
    showMessage("Book deleted.");
    if (editingId === book.id) stopEditing();
    loadBooks();
  } catch (err) {
    showMessage(err.message, true);
  }
}

async function borrowBook(book) {
  const name = prompt('Who is borrowing "' + book.title + '"?');
  if (name === null) return;   // user pressed Cancel
  try {
    await api("POST", API + "/" + book.id + "/borrow", { borrower: name });
    showMessage('"' + book.title + '" borrowed by ' + name + ".");
    loadBooks();
  } catch (err) {
    showMessage(err.message, true);
  }
}

async function returnBook(book) {
  try {
    await api("POST", API + "/" + book.id + "/return");
    showMessage('"' + book.title + '" returned.');
    loadBooks();
  } catch (err) {
    showMessage(err.message, true);
  }
}

// ---------- Search and filter ----------

searchInput.addEventListener("input", loadBooks);
filterSelect.addEventListener("change", loadBooks);

loadBooks();
