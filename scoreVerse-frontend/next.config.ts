import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  images: {
    remotePatterns: [
      {
        protocol: "http",
        hostname: "localhost",
        port: "8080",
        pathname: "/api/v1/media/**",
      },
      {
        // Render backend URL, e.g. https://scoreverse-backend.onrender.com
        protocol: "https",
        hostname: "**.onrender.com",
        pathname: "/api/v1/media/**",
      },
    ],
  },
};

export default nextConfig;
