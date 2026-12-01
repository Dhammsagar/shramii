const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export function validateEmail(email: string): string | null {
  if (!email.trim()) return 'Email is required';
  return EMAIL_PATTERN.test(email.trim()) ? null : 'Enter a valid email';
}

export function validatePassword(password: string, minLength = 1): string | null {
  if (!password) return 'Password is required';
  return password.length < minLength ? `Password must be at least ${minLength} characters` : null;
}
