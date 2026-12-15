$(function () {
    var chat = $('#chat');
    var chatList = $('#chat-messages');
    var chatForm = $('#chat-form');
    if (chat.length === 0) return;

    var lastMsgId = parseInt(chat.attr('data-last-id') || '0', 10);
    var ticketId = chat.attr('data-ticket-id');
    var fileUrl = chat.attr('data-file-url') || appUrl('/files?ticket=' + encodeURIComponent(ticketId) + '&id=');

    function renderMessage(msg) {
        var item = $('<div class="chat-message"></div>').attr('data-id', msg.id);
        if (msg.mine) item.addClass('mine');
        if (msg.fromAdmin) item.addClass('admin');

        $('<div class="chat-head"></div>')
            .text(msg.senderUsername + (msg.fromAdmin ? ' (поддержка)' : '') + ' · ' + msg.createdAt)
            .appendTo(item);
        $('<div class="chat-text"></div>').text(msg.text || '').appendTo(item);

        if (msg.fileId) {
            $('<a class="chat-file"></a>')
                .attr('href', fileUrl + msg.fileId)
                .text(msg.fileName || 'Вложение')
                .appendTo(item);
        }
        return item;
    }

    function scrollDown() {
        chatList.scrollTop(chatList[0].scrollHeight);
    }

    function pollMessages() {
        if (document.hidden) return;

        $.ajax({
            url: appUrl('/support/ticket?id=' + encodeURIComponent(ticketId) + '&after=' + lastMsgId),
            type: 'GET',
            success: function (messages) {
                if (messages.length === 0) return;

                var list = chatList[0];
                var stick = list.scrollTop + list.clientHeight >= list.scrollHeight - 40;
                $.each(messages, function (i, m) {
                    if (m.id > lastMsgId) {
                        chatList.append(renderMessage(m));
                        lastMsgId = m.id;
                    }
                });
                if (stick) {
                    scrollDown();
                }
            }
        });
    }

    chatForm.on('submit', function (e) {
        e.preventDefault();

        var box = chatForm.find('[data-message]');
        var button = chatForm.find('[type="submit"]');
        if (!$.trim(chatForm.find('[name="text"]').val())) {
            showMessage(box, 'Введите сообщение', false);
            return;
        }

        button.prop('disabled', true);
        $.ajax({
            url: chatForm.attr('action'),
            type: 'POST',
            data: new FormData(this),
            processData: false,
            contentType: false,
            success: function () {
                chatForm[0].reset();
                showMessage(box, '', true);
                pollMessages();
                scrollDown();
            },
            error: function (xhr) {
                showMessage(box, errorText(xhr), false);
            },
            complete: function () {
                button.prop('disabled', false);
            }
        });
    });

    scrollDown();
    setInterval(pollMessages, 3000);
});
