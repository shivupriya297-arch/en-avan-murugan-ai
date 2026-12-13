
const chatData = {
    avan: {
        name: "EN AVAN 💗",
        image: "avan.webp",
        welcome: "Hey di... enna panra? Innikku en kooda pesalama? 💗"
    },

    murugan: {
        name: "MURUGAN 🙏",
        image: "murugan.webp",
        welcome: "Vanakkam di! Eppadi irukka? Un manasula irukkuradha sollu."
    }
};

let currentChat = "";

let chatHistory = {
    avan: [],
    murugan: []
};

let isSending = false;


// =====================================
// OPEN CHAT
// =====================================

function openChat(person) {

    currentChat = person;

    document.getElementById("homePage").style.display = "none";

    document.getElementById("chatPage").classList.remove("hidden");
    document.getElementById("chatPage").style.display = "flex";

    const data = chatData[person];

    document.getElementById("chatName").textContent = data.name;

    document.getElementById("chatAvatar").innerHTML =
        `<img src="${data.image}" alt="${data.name}">`;

    const messages = document.getElementById("messages");

    messages.innerHTML = "";

    addMessage(data.welcome, "bot-message");

    // Restore previous conversation
    chatHistory[person].forEach(item => {

        addMessage(
            item.text,
            item.role === "user"
                ? "user-message"
                : "bot-message"
        );

    });

    // Load separate wallpaper
    loadWallpaper();

    // Close wallpaper popup
    document.getElementById("wallpaperPanel").classList.add("hidden");
}


// =====================================
// GO HOME
// =====================================

function goHome() {

    document.getElementById("chatPage").style.display = "none";

    document.getElementById("homePage").style.display = "block";

    currentChat = "";

    document.getElementById("wallpaperPanel").classList.add("hidden");
}


// =====================================
// ADD MESSAGE
// =====================================

function addMessage(message, className) {

    const messages = document.getElementById("messages");

    const messageDiv = document.createElement("div");

    messageDiv.className = "message " + className;

    messageDiv.textContent = message;

    messages.appendChild(messageDiv);

    messages.scrollTop = messages.scrollHeight;

    return messageDiv;
}


// =====================================
// SEND MESSAGE TO GEMINI
// =====================================

async function sendMessage() {

    const input = document.getElementById("messageInput");

    const message = input.value.trim();

    if (message === "" || currentChat === "" || isSending) {
        return;
    }

    const selectedChat = currentChat;

    addMessage(message, "user-message");

    input.value = "";

    isSending = true;

    input.disabled = true;

    const typingMessage = addMessage(
        "Typing...",
        "bot-message"
    );

    try {

        const response = await fetch("/api/chat", {

            method: "POST",

            headers: {
                "Content-Type": "application/json"
            },

            body: JSON.stringify({

                persona: selectedChat,

                message: message,

                history: chatHistory[selectedChat]

            })
        });

        const data = await response.json();

        if (!response.ok) {
            throw new Error("Server error: " + response.status);
        }

        if (!data.reply) {
            throw new Error("AI response empty");
        }

        // Human-like typing delay
        const typingDelay = Math.min(
            6000,
            Math.max(1500, data.reply.length * 25)
        );

        await new Promise(resolve =>
            setTimeout(resolve, typingDelay)
        );

        typingMessage.remove();

        // Save separate conversation
        chatHistory[selectedChat].push(
            {
                role: "user",
                text: message
            },
            {
                role: "assistant",
                text: data.reply
            }
        );

        if (currentChat === selectedChat) {

            addMessage(data.reply, "bot-message");

        }

    } catch (error) {

        typingMessage.remove();

        console.error("Chat Error:", error);

        if (currentChat === selectedChat) {

            addMessage(
                "Connection-la konjam problem irukku di. Again try pannalam.",
                "bot-message"
            );

        }

    } finally {

        isSending = false;

        input.disabled = false;

        if (currentChat === selectedChat) {
            input.focus();
        }

    }
}


// =====================================
// ENTER KEY SUPPORT
// =====================================

document.getElementById("messageInput")
    .addEventListener("keydown", function(event) {

        if (event.key === "Enter") {
            sendMessage();
        }

    });


// =====================================
// WALLPAPER CHANGE FEATURE
// =====================================

const wallpaperBtn = document.getElementById("wallpaperBtn");

const wallpaperInput = document.getElementById("wallpaperInput");

const wallpaperPanel = document.getElementById("wallpaperPanel");

const galleryWallpaperBtn =
    document.getElementById("galleryWallpaperBtn");


// Predefined wallpapers

const wallpaperChoices = {

    pink: "linear-gradient(135deg, #250014, #8b0050, #230016)",

    purple: "linear-gradient(135deg, #18051c, #580044)",

    dark: "linear-gradient(135deg, #050505, #252025)",

    rose: "linear-gradient(135deg, #3b001e, #b00060, #260018)",

    galaxy: "linear-gradient(135deg, #080b20, #3c0059, #19001f)"

};


// Apply wallpaper

function applyWallpaper(value) {

    const area = document.getElementById("messages");

    if (!area || !currentChat) {
        return;
    }

    area.style.backgroundImage = value;

    area.style.backgroundSize = "cover";

    area.style.backgroundPosition = "center";

    area.style.backgroundRepeat = "no-repeat";

    localStorage.setItem(
        "wallpaper_" + currentChat,
        value
    );

}


// Load saved wallpaper

function loadWallpaper() {

    const area = document.getElementById("messages");

    if (!area || !currentChat) {
        return;
    }

    const savedWallpaper = localStorage.getItem(
        "wallpaper_" + currentChat
    );

    if (savedWallpaper) {

        applyWallpaper(savedWallpaper);

    } else {

        area.style.backgroundImage =
            "linear-gradient(135deg, #250014, #10000d)";

    }

}


// Open and close wallpaper popup

if (wallpaperBtn && wallpaperPanel) {

    wallpaperBtn.addEventListener("click", function() {

        wallpaperPanel.classList.toggle("hidden");

    });

}


// Preset wallpaper selection

document.querySelectorAll(".wallpaper-option").forEach(option => {

    option.addEventListener("click", function() {

        const selected = this.dataset.wallpaper;

        const wallpaper = wallpaperChoices[selected];

        if (wallpaper) {

            applyWallpaper(wallpaper);

            wallpaperPanel.classList.add("hidden");

        }

    });

});


// Open gallery

if (galleryWallpaperBtn && wallpaperInput) {

    galleryWallpaperBtn.addEventListener("click", function() {

        wallpaperInput.click();

    });

}


// Upload own image

if (wallpaperInput) {

    wallpaperInput.addEventListener("change", function(event) {

        const file = event.target.files[0];

        if (!file) {
            return;
        }

        if (!file.type.startsWith("image/")) {

            alert("Image file mattum select pannu.");

            return;

        }

        const reader = new FileReader();

        reader.onload = function() {

            const imageWallpaper =
                `url("${reader.result}")`;

            applyWallpaper(imageWallpaper);

            wallpaperPanel.classList.add("hidden");

        };

        reader.readAsDataURL(file);

        wallpaperInput.value = "";

    });

}


// Initial wallpaper setup

if (wallpaperPanel) {
    wallpaperPanel.classList.add("hidden");
}
