export function getApiError(error) {
  if (error.response) {
    const data = error.response.data
    return {
      message: data?.message ?? 'Something went wrong. Please try again.',
      fieldErrors: data?.validationErrors ?? {},
    }
  }
  return {
    message: error.request ? 'Cannot reach the server. Please try again.' : error.message,
    fieldErrors: {},
  }
}
