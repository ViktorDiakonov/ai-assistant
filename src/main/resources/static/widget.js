(function () {
    const style = document.createElement('style');
    style.innerHTML = `
        #ai-widget-button { position: fixed; bottom: 20px; right: 20px; width: 60px; height: 60px; border-radius: 50%; background: #007bff; color: white; border: none; cursor: pointer; font-size: 24px; box-shadow: 0 4px 10px rgba(0,0,0,0.2); z-index: 9999; }
        #ai-widget-box { display: none; position: fixed; bottom: 90px; right: 20px; width: 700px; height: 650px; background: white; border-radius: 12px; box-shadow: 0 5px 20px rgba(0,0,0,0.15); flex-direction: column; overflow: hidden; font-family: sans-serif; z-index: 9999; }
        .ai-header { background: #007bff; color: white; padding: 12px; font-weight: bold; }
        .ai-messages { flex: 1; padding: 10px; overflow-y: auto; font-size: 14px; display: flex; flex-direction: column; gap: 8px; }
        .msg { padding: 8px 12px; border-radius: 8px; max-width: 80%; word-break: break-word; }
        .user { background: #e3f2fd; align-self: flex-end; }
        .bot { background: #f1f1f1; align-self: flex-start; }
        .ai-input-area { display: flex; border-top: 1px solid #ddd; }
        .ai-input-area input { flex: 1; border: none; padding: 10px; outline: none; }
        .ai-input-area button { background: #007bff; color: white; border: none; padding: 10px 15px; cursor: pointer; }
        .msg.bot h2 { font-size: 1.3em; margin: 12px 0 6px; color: #2c3e50; border-bottom: 1px solid #e0e0e0; padding-bottom: 4px; }
.msg.bot h3 { font-size: 1.1em; margin: 10px 0 4px; color: #34495e; }
.msg.bot ul, .msg.bot ol { margin: 6px 0 6px 20px; padding: 0; }
.msg.bot li { margin-bottom: 4px; }
.msg.bot strong { font-weight: 600; }
.msg.bot p { margin: 6px 0; line-height: 1.5; }
    `;
    document.head.appendChild(style);

    const widgetHTML = `
        <button id="ai-widget-button">💬</button>
        <div id="ai-widget-box">
            <div class="ai-header">AI Помічник</div>
            <div class="ai-messages" id="ai-messages">
                <div class="msg bot">Вітаю! Задайте запитання за завантаженими документами.</div>
            </div>
            <div class="ai-input-area">
                <input type="text" id="ai-input" placeholder="Напишіть запитання..." />
                <button id="ai-send">></button>
            </div>
        </div>
    `;
    const container = document.createElement('div');
    container.innerHTML = widgetHTML;
    document.body.appendChild(container);

    const btn = document.getElementById('ai-widget-button');
    const box = document.getElementById('ai-widget-box');
    const sendBtn = document.getElementById('ai-send');
    const input = document.getElementById('ai-input');
    const messages = document.getElementById('ai-messages');

    btn.onclick = () => box.style.display = box.style.display === 'flex' ? 'none' : 'flex';

    async function sendMessage() {
        const text = input.value.trim();
        if (!text) return;

        messages.innerHTML += `<div class="msg user">${text}</div>`;
        input.value = '';
        messages.scrollTop = messages.scrollHeight;

        try {
            const response = await fetch('/api/chat', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ message: text })
            });
            const data = await response.json();
            //messages.innerHTML += `<div class="msg bot">${data.answer}</div>`;
            const safeHtml = DOMPurify.sanitize(data.html || data.answer);
            messages.innerHTML += `<div class="msg bot">${safeHtml}</div>`;
        } catch (e) {
            messages.innerHTML += `<div class="msg bot" style="color:red">Помилка з'єднання.</div>`;
        }
        messages.scrollTop = messages.scrollHeight;
    }

    sendBtn.onclick = sendMessage;
    input.onkeypress = (e) => { if (e.key === 'Enter') sendMessage(); };
})();