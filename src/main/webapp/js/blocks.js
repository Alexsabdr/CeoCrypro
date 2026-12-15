$(function () {
    var verifyBtn = $('#verify-btn');
    var verifyOut = $('#verify-result');

    verifyBtn.on('click', function () {
        verifyBtn.prop('disabled', true);
        showMessage(verifyOut, 'Проверяем цепочку...', true);

        $.ajax({
            url: appUrl('/blocks/verify'),
            type: 'GET',
            success: function (result) {
                var text = result.valid ? result.message : result.message + ' (проверено блоков: ' + result.checkedBlocks + ')';
                showMessage(verifyOut, text, result.valid);

                if (!result.valid && result.brokenBlockId) {
                    $('<a></a>')
                        .attr('href', appUrl('/blocks/details?id=' + result.brokenBlockId))
                        .text(' Перейти к блоку #' + result.brokenBlockId)
                        .appendTo(verifyOut);
                }
            },
            error: function (xhr) {
                showMessage(verifyOut, errorText(xhr), false);
            },
            complete: function () {
                verifyBtn.prop('disabled', false);
            }
        });
    });
});
