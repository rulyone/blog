// Tailwind reads every class name it finds in these files and writes the
// matching rules to src/main/resources/static/css/tailwind.css.
//
// A class that appears nowhere in them gets no rule. That includes classes
// typed into the body of a post, which lives in the database: add those to
// "safelist" below, then rebuild with tailwind/build.sh.
module.exports = {
  content: [
    './src/main/resources/templates/**/*.html',
    './src/main/resources/static/js/**/*.js',
  ],
  safelist: [],
  theme: {
    extend: {},
  },
  plugins: [],
};
