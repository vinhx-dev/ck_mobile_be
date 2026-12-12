package com.example.ecom.backend.service.email.template;

/** Nội dung HTML của các email hệ thống gửi đi. Tách riêng để EmailServiceImpl chỉ lo việc gửi. */
public final class EmailTemplates {

    private EmailTemplates() {
    }

    public static String otpEmail(String fromName, String fullName, String otpCode) {
        String safeName = (fullName != null && !fullName.isBlank()) ? fullName : "Quý khách";
        return """
                <!DOCTYPE html>
                <html lang="vi">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Xác thực tài khoản</title>
                </head>
                <body style="font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #f4f6f8; margin: 0; padding: 24px;">
                    <table align="center" border="0" cellpadding="0" cellspacing="0" width="100%%" style="max-width: 560px; background-color: #ffffff; border-radius: 12px; box-shadow: 0 4px 12px rgba(0,0,0,0.06); overflow: hidden;">
                        <tr>
                            <td style="background: linear-gradient(135deg, #2563eb, #1d4ed8); padding: 32px 24px; text-align: center;">
                                <h1 style="color: #ffffff; margin: 0; font-size: 24px; font-weight: bold; letter-spacing: 0.5px;">%s</h1>
                                <p style="color: #bfdbfe; margin: 8px 0 0 0; font-size: 14px;">Xác thực địa chỉ email</p>
                            </td>
                        </tr>
                        <tr>
                            <td style="padding: 32px 28px;">
                                <p style="font-size: 16px; color: #1f2937; margin: 0 0 16px 0;">Xin chào <strong>%s</strong>,</p>
                                <p style="font-size: 14px; color: #4b5563; line-height: 1.6; margin: 0 0 24px 0;">
                                    Cảm ơn bạn đã đăng ký tài khoản. Để hoàn tất quy trình đăng ký và bảo mật tài khoản, vui lòng nhập mã OTP dưới đây vào ứng dụng:
                                </p>
                                <div style="text-align: center; margin: 24px 0;">
                                    <div style="display: inline-block; background-color: #eff6ff; border: 2px dashed #3b82f6; border-radius: 10px; padding: 16px 36px;">
                                        <span style="font-family: 'Courier New', monospace; font-size: 34px; font-weight: bold; letter-spacing: 8px; color: #1d4ed8;">%s</span>
                                    </div>
                                </div>
                                <p style="font-size: 13px; color: #dc2626; text-align: center; margin: 16px 0 24px 0; font-weight: 500;">
                                    ⏰ Mã xác thực này có hiệu lực trong vòng <strong>5 phút</strong>.
                                </p>
                                <p style="font-size: 13px; color: #6b7280; line-height: 1.5; margin: 0 0 8px 0;">
                                    * Vì lý do bảo mật, vui lòng không chia sẻ mã OTP này cho bất kỳ ai.
                                </p>
                                <p style="font-size: 13px; color: #6b7280; line-height: 1.5; margin: 0;">
                                    * Nếu bạn không thực hiện yêu cầu này, vui lòng bỏ qua email.
                                </p>
                            </td>
                        </tr>
                        <tr>
                            <td style="background-color: #f9fafb; padding: 20px 28px; text-align: center; border-top: 1px solid #e5e7eb;">
                                <p style="font-size: 12px; color: #9ca3af; margin: 0;">
                                    Email này được gửi tự động từ hệ thống %s. Vui lòng không phản hồi email này.
                                </p>
                            </td>
                        </tr>
                    </table>
                </body>
                </html>
                """.formatted(fromName, safeName, otpCode, fromName);
    }

    public static String welcomeEmail(String fromName, String fullName) {
        String safeName = (fullName != null && !fullName.isBlank()) ? fullName : "Bạn";
        return """
                <!DOCTYPE html>
                <html lang="vi">
                <head>
                    <meta charset="UTF-8">
                    <title>Chào mừng thành viên mới</title>
                </head>
                <body style="font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #f4f6f8; margin: 0; padding: 24px;">
                    <table align="center" border="0" cellpadding="0" cellspacing="0" width="100%%" style="max-width: 560px; background-color: #ffffff; border-radius: 12px; box-shadow: 0 4px 12px rgba(0,0,0,0.06); overflow: hidden;">
                        <tr>
                            <td style="background: linear-gradient(135deg, #10b981, #059669); padding: 32px 24px; text-align: center;">
                                <h1 style="color: #ffffff; margin: 0; font-size: 24px; font-weight: bold;">Kích hoạt tài khoản thành công!</h1>
                            </td>
                        </tr>
                        <tr>
                            <td style="padding: 32px 28px;">
                                <p style="font-size: 16px; color: #1f2937; margin: 0 0 16px 0;">Xin chào <strong>%s</strong>,</p>
                                <p style="font-size: 14px; color: #4b5563; line-height: 1.6; margin: 0 0 16px 0;">
                                    Chúc mừng bạn đã kích hoạt thành công tài khoản tại <strong>%s</strong>.
                                </p>
                                <p style="font-size: 14px; color: #4b5563; line-height: 1.6; margin: 0 0 24px 0;">
                                    Bây giờ bạn có thể đăng nhập vào ứng dụng và bắt đầu trải nghiệm mua sắm trực tuyến tuyệt vời.
                                </p>
                            </td>
                        </tr>
                        <tr>
                            <td style="background-color: #f9fafb; padding: 20px 28px; text-align: center; border-top: 1px solid #e5e7eb;">
                                <p style="font-size: 12px; color: #9ca3af; margin: 0;">© 2026 %s. All rights reserved.</p>
                            </td>
                        </tr>
                    </table>
                </body>
                </html>
                """.formatted(safeName, fromName, fromName);
    }
}
