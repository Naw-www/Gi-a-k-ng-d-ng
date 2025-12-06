package com.google.firebase.console.appshop;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.firebase.console.appshop.model.Comment;

import java.util.List;

public class CommentAdapter extends ArrayAdapter<Comment> {

    public CommentAdapter(@NonNull Context context, @NonNull List<Comment> comments) {
        super(context, 0, comments);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.list_item_comment, parent, false);
        }

        Comment comment = getItem(position);

        ImageView ivAvatar = convertView.findViewById(R.id.iv_commenter_avatar);
        TextView tvName = convertView.findViewById(R.id.tv_commenter_name);
        RatingBar ratingBar = convertView.findViewById(R.id.comment_rating_bar);
        TextView tvCommentText = convertView.findViewById(R.id.tv_comment_text);

        if (comment != null) {
            tvName.setText(comment.getUserDisplayName());
            tvCommentText.setText(comment.getCommentText());
            ratingBar.setRating(comment.getRating());

            Glide.with(getContext())
                    .load(comment.getUserAvatarUrl())
                    .diskCacheStrategy(DiskCacheStrategy.ALL) // Cache the image
                    .placeholder(R.mipmap.ic_launcher_round)
                    .error(R.mipmap.ic_launcher_round)
                    .into(ivAvatar);
        }

        return convertView;
    }
}
