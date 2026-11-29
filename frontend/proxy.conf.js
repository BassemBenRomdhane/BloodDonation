// In dev, /api is proxied to the Spring Boot backend (port 8081). Override with API_TARGET=http://host:port
module.exports = {
  '/api': { target: process.env.API_TARGET || 'http://localhost:8081', secure: false, changeOrigin: true },
};
