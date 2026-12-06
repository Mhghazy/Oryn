import { HeadContent, Outlet, Scripts, createRootRoute } from '@tanstack/react-router'
import studioCss from '../styles/studio.css?url'

export const Route = createRootRoute({
  head: () => ({
    meta: [
      { charSet: 'utf-8' },
      { name: 'viewport', content: 'width=device-width, initial-scale=1' },
      { title: 'ORYN Synthetic Studio — Dev-Only Firestore Seeder' },
    ],
    links: [{ rel: 'stylesheet', href: studioCss }],
  }),
  component: RootDocument,
})

function RootDocument() {
  return (
    <html lang="en">
      <head>
        <HeadContent />
      </head>
      <body>
        <Outlet />
        <Scripts />
      </body>
    </html>
  )
}
