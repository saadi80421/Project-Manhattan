/* ===== Project Manhattan - XOR + LSB steganography (runs fully in the browser) ===== */
const MAGIC = [0x4d, 0x4e, 0x48, 0x54]; // "MNHT"
const HEADER_BYTES = 8;                  // 4 magic + 4 length

const $ = (id) => document.getElementById(id);

/* ---------- helpers ---------- */
function xorBytes(bytes, key) {
    const k = new TextEncoder().encode(key);
    const out = new Uint8Array(bytes.length);
    for (let i = 0; i < bytes.length; i++) out[i] = bytes[i] ^ k[i % k.length];
    return out;
}

function buildPayload(text, key) {
    const body = xorBytes(new TextEncoder().encode(text), key);
    const payload = new Uint8Array(HEADER_BYTES + body.length);
    payload.set(MAGIC, 0);
    new DataView(payload.buffer).setUint32(4, body.length);
    payload.set(body, HEADER_BYTES);
    return payload;
}

/* slots = number of hidden-bit positions; get(i)/set(i,v) read/write one byte slot */
function embed(payload, slots, get, set) {
    if (payload.length * 8 > slots) throw new Error("Message is too long for this file.");
    for (let i = 0; i < payload.length * 8; i++) {
        const bit = (payload[i >> 3] >> (7 - (i & 7))) & 1;
        set(i, (get(i) & 0xfe) | bit);
    }
}

function readBytes(get, startBit, count) {
    const out = new Uint8Array(count);
    for (let b = 0; b < count * 8; b++) {
        out[b >> 3] |= (get(startBit + b) & 1) << (7 - (b & 7));
    }
    return out;
}

function extract(slots, get, key) {
    if (slots < HEADER_BYTES * 8) throw new Error("No hidden message found.");
    const head = readBytes(get, 0, HEADER_BYTES);
    if (!MAGIC.every((m, i) => head[i] === m)) throw new Error("No hidden message found in this file.");
    const len = new DataView(head.buffer).getUint32(4);
    if ((HEADER_BYTES + len) * 8 > slots) throw new Error("Hidden data is corrupted.");
    const body = readBytes(get, HEADER_BYTES * 8, len);
    try {
        return new TextDecoder("utf-8", { fatal: true }).decode(xorBytes(body, key));
    } catch {
        throw new Error("Wrong secret key.");
    }
}

function setStatus(el, msg, ok) {
    el.textContent = msg;
    el.className = "status " + (msg ? (ok ? "ok" : "err") : "");
}

function download(blob, name, linkEl) {
    if (linkEl.dataset.url) URL.revokeObjectURL(linkEl.dataset.url);
    const url = URL.createObjectURL(blob);
    linkEl.dataset.url = url;
    linkEl.href = url;
    linkEl.download = name;
    linkEl.hidden = false;
    return url;
}

function copyFrom(btn, area) {
    btn.addEventListener("click", async () => {
        if (!area.value) return;
        try { await navigator.clipboard.writeText(area.value); } catch { area.select(); document.execCommand("copy"); }
        const old = btn.textContent; btn.textContent = "Copied!";
        setTimeout(() => (btn.textContent = old), 1200);
    });
}

function wireFilePicker(inputId, nameId, onFile) {
    $(inputId).addEventListener("change", (e) => {
        const f = e.target.files[0];
        $(nameId).textContent = f ? f.name : "No file chosen";
        if (f) onFile(f);
    });
}

/* ================= IMAGE ================= */
function imageToPixels(img) {
    const c = document.createElement("canvas");
    c.width = img.naturalWidth; c.height = img.naturalHeight;
    const ctx = c.getContext("2d", { willReadFrequently: true });
    ctx.fillStyle = "#fff"; ctx.fillRect(0, 0, c.width, c.height); // force opaque so RGB is never altered
    ctx.drawImage(img, 0, 0);
    return { c, ctx, data: ctx.getImageData(0, 0, c.width, c.height) };
}

function loadImage(file) {
    return new Promise((res, rej) => {
        const img = new Image();
        img.onload = () => res(img);
        img.onerror = () => rej(new Error("Could not read this image."));
        img.src = URL.createObjectURL(file);
    });
}

function initImagePage() {
    let encImg = null, decImg = null;

    wireFilePicker("encFile", "encName", async (f) => {
        try {
            encImg = await loadImage(f);
            $("encPreview").innerHTML = ""; $("encPreview").appendChild(encImg.cloneNode());
            const cap = Math.floor((encImg.naturalWidth * encImg.naturalHeight * 3) / 8) - HEADER_BYTES;
            $("encCap").textContent = "Capacity: about " + cap.toLocaleString() + " bytes of text.";
        } catch (e) { setStatus($("encStatus"), e.message, false); }
    });

    wireFilePicker("decFile", "decName", async (f) => {
        try {
            decImg = await loadImage(f);
            $("decPreview").innerHTML = ""; $("decPreview").appendChild(decImg.cloneNode());
        } catch (e) { setStatus($("decStatus"), e.message, false); }
    });

    $("encBtn").addEventListener("click", () => {
        const st = $("encStatus"); setStatus(st, "", true);
        try {
            const text = $("encText").value, key = $("encKey").value;
            if (!encImg) throw new Error("Please upload an image first.");
            if (!text) throw new Error("Enter the message to hide.");
            if (!key) throw new Error("Enter a secret key.");
            const { c, ctx, data } = imageToPixels(encImg);
            const px = data.data;
            const slot = (i) => Math.floor(i / 3) * 4 + (i % 3); // skip alpha channel
            embed(buildPayload(text, key), c.width * c.height * 3, (i) => px[slot(i)], (i, v) => (px[slot(i)] = v));
            ctx.putImageData(data, 0, 0);
            c.toBlob((blob) => {
                const url = download(blob, "manhattan-encrypted.png", $("encDownload"));
                $("encResult").innerHTML = `<img src="${url}" alt="Encrypted image">`;
                setStatus(st, "Message hidden successfully. Download the PNG below.", true);
            }, "image/png");
        } catch (e) { setStatus(st, e.message, false); }
    });

    $("decBtn").addEventListener("click", () => {
        const st = $("decStatus"); setStatus(st, "", true);
        try {
            const key = $("decKey").value;
            if (!decImg) throw new Error("Please upload the encrypted image.");
            if (!key) throw new Error("Enter the secret key.");
            const px = imageToPixels(decImg).data.data;
            const slot = (i) => Math.floor(i / 3) * 4 + (i % 3);
            $("decResult").value = extract(decImg.naturalWidth * decImg.naturalHeight * 3, (i) => px[slot(i)], key);
            setStatus(st, "Message revealed.", true);
        } catch (e) { $("decResult").value = ""; setStatus(st, e.message, false); }
    });

    copyFrom($("decCopy"), $("decResult"));
}

/* ================= AUDIO (PCM WAV) ================= */
function parseWav(buf) {
    const v = new DataView(buf);
    const tag = (o) => String.fromCharCode(v.getUint8(o), v.getUint8(o + 1), v.getUint8(o + 2), v.getUint8(o + 3));
    if (buf.byteLength < 44 || tag(0) !== "RIFF" || tag(8) !== "WAVE") throw new Error("This is not a valid WAV file.");
    let off = 12, fmt = null, dataStart = -1, dataLen = 0;
    while (off + 8 <= buf.byteLength) {
        const id = tag(off), size = v.getUint32(off + 4, true);
        if (id === "fmt ") fmt = { tag: v.getUint16(off + 8, true), bits: v.getUint16(off + 22, true) };
        if (id === "data") { dataStart = off + 8; dataLen = Math.min(size, buf.byteLength - dataStart); break; }
        off += 8 + size + (size & 1);
    }
    if (!fmt || dataStart < 0) throw new Error("WAV file is missing audio data.");
    if (fmt.tag !== 1) throw new Error("Only uncompressed PCM WAV files are supported.");
    const step = fmt.bits / 8; // bytes per sample; we use the low byte of each sample
    return { dataStart, step, slots: Math.floor(dataLen / step) };
}

function initAudioPage() {
    let encBuf = null, decBuf = null;

    const readFile = (f) => f.arrayBuffer();

    wireFilePicker("encFile", "encName", async (f) => {
        try {
            encBuf = await readFile(f);
            const info = parseWav(encBuf);
            $("encPreview").innerHTML = `<audio controls src="${URL.createObjectURL(f)}"></audio>`;
            $("encCap").textContent = "Capacity: about " + (Math.floor(info.slots / 8) - HEADER_BYTES).toLocaleString() + " bytes of text.";
            setStatus($("encStatus"), "", true);
        } catch (e) { encBuf = null; setStatus($("encStatus"), e.message, false); }
    });

    wireFilePicker("decFile", "decName", async (f) => {
        try {
            decBuf = await readFile(f);
            parseWav(decBuf);
            $("decPreview").innerHTML = `<audio controls src="${URL.createObjectURL(f)}"></audio>`;
            setStatus($("decStatus"), "", true);
        } catch (e) { decBuf = null; setStatus($("decStatus"), e.message, false); }
    });

    $("encBtn").addEventListener("click", () => {
        const st = $("encStatus"); setStatus(st, "", true);
        try {
            const text = $("encText").value, key = $("encKey").value;
            if (!encBuf) throw new Error("Please upload a WAV audio file first.");
            if (!text) throw new Error("Enter the message to hide.");
            if (!key) throw new Error("Enter a secret key.");
            const info = parseWav(encBuf);
            const bytes = new Uint8Array(encBuf.slice(0)); // work on a copy
            const at = (i) => info.dataStart + i * info.step;
            embed(buildPayload(text, key), info.slots, (i) => bytes[at(i)], (i, v) => (bytes[at(i)] = v));
            const blob = new Blob([bytes], { type: "audio/wav" });
            const url = download(blob, "manhattan-encrypted.wav", $("encDownload"));
            $("encResult").innerHTML = `<audio controls src="${url}"></audio>`;
            setStatus(st, "Message hidden successfully. Download the WAV below.", true);
        } catch (e) { setStatus(st, e.message, false); }
    });

    $("decBtn").addEventListener("click", () => {
        const st = $("decStatus"); setStatus(st, "", true);
        try {
            const key = $("decKey").value;
            if (!decBuf) throw new Error("Please upload the encrypted WAV file.");
            if (!key) throw new Error("Enter the secret key.");
            const info = parseWav(decBuf);
            const bytes = new Uint8Array(decBuf);
            $("decResult").value = extract(info.slots, (i) => bytes[info.dataStart + i * info.step], key);
            setStatus(st, "Message revealed.", true);
        } catch (e) { $("decResult").value = ""; setStatus(st, e.message, false); }
    });

    copyFrom($("decCopy"), $("decResult"));
}

/* =====================================
   PROJECT MANHATTAN
   TEXT ENCRYPTION & DECRYPTION
===================================== */

// ---------- CAESAR CIPHER ----------

function textCaesar(text, shift, decrypt = false) {
    shift = Number(shift);

    if (decrypt) {
        shift = -shift;
    }

    return text.replace(/[a-z]/gi, char => {
        const base = char === char.toUpperCase() ? 65 : 97;

        return String.fromCharCode(
            ((char.charCodeAt(0) - base + shift % 26 + 26) % 26) + base
        );
    });
}


// ---------- VIGENERE CIPHER ----------

function textVigenere(text, key, decrypt = false) {
    key = key.toUpperCase().replace(/[^A-Z]/g, "");

    if (!key) {
        throw new Error("Vigenere key must contain letters.");
    }

    let result = "";
    let keyIndex = 0;

    for (let char of text) {
        if (/[a-z]/i.test(char)) {
            const base = char === char.toUpperCase() ? 65 : 97;

            const keyShift =
                key.charCodeAt(keyIndex % key.length) - 65;

            const shift = decrypt ? -keyShift : keyShift;

            result += String.fromCharCode(
                ((char.charCodeAt(0) - base + shift + 26) % 26) + base
            );

            keyIndex++;
        } else {
            result += char;
        }
    }

    return result;
}


// ---------- RAIL FENCE ENCRYPTION ----------

function textRailFenceEncrypt(text, rails) {
    rails = Number(rails);

    if (!Number.isInteger(rails) || rails < 2) {
        throw new Error("Rail Fence key must be at least 2.");
    }

    if (rails >= text.length) {
        return text;
    }

    let fence = Array.from(
        { length: rails },
        () => []
    );

    let rail = 0;
    let direction = 1;

    for (let char of text) {
        fence[rail].push(char);

        if (rail === 0) {
            direction = 1;
        } else if (rail === rails - 1) {
            direction = -1;
        }

        rail += direction;
    }

    return fence.map(row => row.join("")).join("");
}


// ---------- RAIL FENCE DECRYPTION ----------

function textRailFenceDecrypt(text, rails) {
    rails = Number(rails);

    if (!Number.isInteger(rails) || rails < 2) {
        throw new Error("Rail Fence key must be at least 2.");
    }

    if (rails >= text.length) {
        return text;
    }

    let pattern = [];
    let rail = 0;
    let direction = 1;

    for (let i = 0; i < text.length; i++) {
        pattern.push(rail);

        if (rail === 0) {
            direction = 1;
        } else if (rail === rails - 1) {
            direction = -1;
        }

        rail += direction;
    }

    let counts = Array(rails).fill(0);

    pattern.forEach(r => counts[r]++);

    let fence = [];
    let index = 0;

    for (let count of counts) {
        fence.push(text.slice(index, index + count).split(""));
        index += count;
    }

    let positions = Array(rails).fill(0);
    let result = "";

    for (let r of pattern) {
        result += fence[r][positions[r]];
        positions[r]++;
    }

    return result;
}


// ---------- SELECT CIPHER METHOD ----------

function textRunCipher(text, key, method, decrypt = false) {

    switch (method) {

        case "caesar":
            if (!Number.isInteger(Number(key)) ||
                Number(key) < 0 ||
                Number(key) > 25) {
                throw new Error("Caesar key must be a number from 0 to 25.");
            }

            return textCaesar(text, key, decrypt);


        case "vigenere":
            if (!/[a-z]/i.test(key)) {
                throw new Error("Vigenere key must contain letters.");
            }

            return textVigenere(text, key, decrypt);


        case "rail-fence":
            if (!/^\d+$/.test(key) || Number(key) < 2) {
                throw new Error("Rail Fence key must be at least 2.");
            }

            return decrypt
                ? textRailFenceDecrypt(text, key)
                : textRailFenceEncrypt(text, key);


        default:
            throw new Error("Please select a valid cipher method.");
    }
}


// =====================================
// TEXT PAGE INITIALIZATION
// =====================================

function initTextEncryptionPage() {

    const encryptForm = document.getElementById("encrypt-form");
    const decryptForm = document.getElementById("decrypt-form");

    // Do nothing if this is not the Text Encryption page.
    if (!encryptForm || !decryptForm) {
        return;
    }

    // ---------- GET ELEMENTS ----------

    const plainText = document.getElementById("plain-text");
    const encryptKey = document.getElementById("encrypt-key");
    const encryptMethod = document.getElementById("encrypt-method");
    const encryptedResult = document.getElementById("encrypted-result");

    const encryptedText = document.getElementById("encrypted-text");
    const decryptKey = document.getElementById("decrypt-key");
    const decryptMethod = document.getElementById("decrypt-method");
    const decryptedResult = document.getElementById("decrypted-result");


    // ---------- CLEAR ERRORS ----------

    function clearErrors(form) {

        form.querySelectorAll(".input-error").forEach(field => {
            field.classList.remove("input-error");
        });

        form.querySelectorAll(".field-error").forEach(error => {
            error.textContent = "";
        });
    }


    // ---------- SHOW ERROR ----------

    function markError(field, errorId, message) {

        const errorElement = document.getElementById(errorId);

        field.classList.add("input-error");

        if (errorElement) {
            errorElement.textContent = message;
        }

        field.focus();
    }


    // ---------- CLEAR INDIVIDUAL ERROR WHILE TYPING ----------

    const errorFields = [
        [plainText, "plain-text-error"],
        [encryptKey, "encrypt-key-error"],
        [encryptMethod, "encrypt-method-error"],
        [encryptedText, "encrypted-text-error"],
        [decryptKey, "decrypt-key-error"],
        [decryptMethod, "decrypt-method-error"]
    ];

    errorFields.forEach(([field, errorId]) => {

        const clearFieldError = () => {

            field.classList.remove("input-error");

            const errorElement = document.getElementById(errorId);

            if (errorElement) {
                errorElement.textContent = "";
            }
        };

        field.addEventListener("input", clearFieldError);
        field.addEventListener("change", clearFieldError);

    });


    // ---------- ENCRYPTION FORM ----------

    encryptForm.addEventListener("submit", function (event) {

        event.preventDefault();

        clearErrors(encryptForm);

        const text = plainText.value.trim();
        const key = encryptKey.value.trim();
        const method = encryptMethod.value;

        if (!text) {
            markError(
                plainText,
                "plain-text-error",
                "Please enter your original message."
            );
            return;
        }

        if (!key) {
            markError(
                encryptKey,
                "encrypt-key-error",
                "Please enter your secret key."
            );
            return;
        }

        if (!method) {
            markError(
                encryptMethod,
                "encrypt-method-error",
                "Please select a cipher method."
            );
            return;
        }

        try {

            const result = textRunCipher(
                text,
                key,
                method,
                false
            );

            encryptedResult.value = result;

        } catch (error) {

            markError(
                encryptKey,
                "encrypt-key-error",
                error.message
            );

        }

    });


    // ---------- DECRYPTION FORM ----------

    decryptForm.addEventListener("submit", function (event) {

        event.preventDefault();

        clearErrors(decryptForm);

        const text = encryptedText.value.trim();
        const key = decryptKey.value.trim();
        const method = decryptMethod.value;

        if (!text) {
            markError(
                encryptedText,
                "encrypted-text-error",
                "Please enter your encrypted message."
            );
            return;
        }

        if (!key) {
            markError(
                decryptKey,
                "decrypt-key-error",
                "Please enter your secret key."
            );
            return;
        }

        if (!method) {
            markError(
                decryptMethod,
                "decrypt-method-error",
                "Please select a cipher method."
            );
            return;
        }

        try {

            const result = textRunCipher(
                text,
                key,
                method,
                true
            );

            decryptedResult.value = result;

        } catch (error) {

            markError(
                decryptKey,
                "decrypt-key-error",
                error.message
            );

        }

    });


    // ---------- COPY BUTTONS ----------

    document.querySelectorAll("[data-copy]").forEach(button => {

        button.addEventListener("click", async function () {

            const targetId = button.getAttribute("data-copy");
            const target = document.getElementById(targetId);

            if (!target || !target.value) {
                return;
            }

            try {

                await navigator.clipboard.writeText(target.value);

                const oldText = button.textContent;
                button.textContent = "Copied!";

                setTimeout(() => {
                    button.textContent = oldText;
                }, 1500);

            } catch (error) {

                target.select();
                document.execCommand("copy");

            }

        });

    });

}


// ---------- START TEXT ENCRYPTION PAGE ----------

initTextEncryptionPage();



const feedbackForm = document.getElementById("feedbackForm");
const contactStatus = document.getElementById("contactStatus");

feedbackForm.addEventListener("submit", function (event) {

    event.preventDefault();

    contactStatus.className = "contact-status";

    if (!feedbackForm.checkValidity()) {

        feedbackForm.reportValidity();

        return;
    }

    contactStatus.textContent =
        "Your form is valid! Backend connection is required to submit and save feedback.";

    contactStatus.classList.add("success");

});
