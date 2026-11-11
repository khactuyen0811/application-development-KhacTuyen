function success(res, data, message, status = 200) {
  const body = { success: true, data };
  if (message) body.message = message;
  return res.status(status).json(body);
}

function paginated(res, items, { page, limit, total }, message) {
  const safePage = Number(page) || 1;
  const safeLimit = Number(limit) || 20;
  return success(
    res,
    {
      items,
      pagination: {
        page: safePage,
        limit: safeLimit,
        total,
        totalPages: safeLimit > 0 ? Math.ceil(total / safeLimit) : 0,
      },
    },
    message,
    200
  );
}

module.exports = { success, paginated };
