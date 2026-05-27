import random
import string
from flask_mail import Message
from flask import current_app
from datetime import datetime, timedelta
from app.extensions import mail


def send_email(to, subject, body, html=None):
    """Send an email."""
    try:
        msg = Message(
            subject=subject,
            recipients=[to],
            body=body,
            html=html,
        )
        mail.send(msg)
        return True
    except Exception as e:
        current_app.logger.error(f"Failed to send email: {e}")
        return False


def generate_otp():
    """Generate a 6-digit OTP."""
    return ''.join(random.choices(string.digits, k=6))


def send_password_reset_otp(email, otp):
    """Send password reset OTP email."""
    html = f"""
    <div style="font-family: Arial, sans-serif; max-width: 600px; margin: 0 auto;">
        <h2 style="color: #4263eb;">Finance-Track Password Reset</h2>
        <p>You requested to reset your password. Your OTP is:</p>
        <div style="font-size: 32px; font-weight: bold; color: #4263eb; letter-spacing: 8px; text-align: center; padding: 20px; background: #f0f4ff; border-radius: 8px; margin: 20px 0;">{otp}</div>
        <p style="color: #666;">This OTP is valid for 10 minutes.</p>
        <p style="color: #999; font-size: 12px;">If you didn't request this, please ignore this email.</p>
    </div>
    """
    return send_email(
        to=email,
        subject='Finance-Track - Password Reset OTP',
        body=f'Your password reset OTP is: {otp}. Valid for 10 minutes.',
        html=html
    )


def send_login_otp_email(email, otp):
    """Send login verification OTP email."""
    html = f"""
    <div style="font-family: Arial, sans-serif; max-width: 600px; margin: 0 auto;">
        <h2 style="color: #dc2626;">Finance-Track Login Verification</h2>
        <p>Your login verification OTP is:</p>
        <div style="font-size: 32px; font-weight: bold; color: #dc2626; letter-spacing: 8px; text-align: center; padding: 20px; background: #fef2f2; border-radius: 8px; margin: 20px 0;">{otp}</div>
        <p style="color: #666;">This OTP is valid for 10 minutes.</p>
        <p style="color: #999; font-size: 12px;">If you didn't request this, please ignore this email.</p>
    </div>
    """
    return send_email(
        to=email,
        subject='Finance-Track - Login Verification OTP',
        body=f'Your login verification OTP is: {otp}. Valid for 10 minutes.',
        html=html
    )


def send_account_deletion_otp(email, otp):
    """Send account deletion OTP email."""
    html = f"""
    <div style="font-family: Arial, sans-serif; max-width: 600px; margin: 0 auto;">
        <h2 style="color: #dc2626;">Finance-Track - Account Deletion Request</h2>
        <p>You have requested to permanently delete your Finance-Track account. Your confirmation OTP is:</p>
        <div style="font-size: 32px; font-weight: bold; color: #dc2626; letter-spacing: 8px; text-align: center; padding: 20px; background: #fef2f2; border-radius: 8px; margin: 20px 0;">{otp}</div>
        <p style="color: #666;">This OTP is valid for 10 minutes.</p>
        <p style="color: #dc2626; font-weight: bold; font-size: 14px;">Warning: This action is permanent and cannot be undone. All your data will be deleted.</p>
        <p style="color: #999; font-size: 12px;">If you didn't request this, please ignore this email and secure your account.</p>
    </div>
    """
    return send_email(
        to=email,
        subject='Finance-Track - Account Deletion OTP',
        body=f'Your account deletion OTP is: {otp}. Valid for 10 minutes. WARNING: This is permanent.',
        html=html
    )
