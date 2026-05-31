import { cmsApi } from "@/lib/api-client";

export const revalidate = 3600;

export default async function AboutPage() {
  let page = null;
  try {
    page = await cmsApi.getPage("about");
  } catch {}

  return (
    <div className="mx-auto max-w-3xl px-4 py-16 sm:px-6">
      <h1 className="text-3xl font-bold text-gray-900 mb-6">
        {page?.title ?? "Về ScoreVerse"}
      </h1>
      {page?.body ? (
        <div
          className="prose prose-gray max-w-none text-gray-600"
          dangerouslySetInnerHTML={{ __html: page.body }}
        />
      ) : (
        <div className="text-gray-600 space-y-4">
          <p>
            ScoreVerse là nền tảng mua bán và khám phá bản nhạc số dành cho người yêu âm nhạc Việt Nam.
          </p>
          <p>
            Chúng tôi cung cấp hàng trăm bản nhạc chất lượng cao từ các nhạc sĩ tài năng, với khả năng preview trước khi mua và đăng ký Pro để stream toàn bộ catalog.
          </p>
        </div>
      )}
    </div>
  );
}
